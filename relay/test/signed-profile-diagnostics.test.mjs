import test from 'node:test';
import assert from 'node:assert/strict';
import {loadSignedProfile,PROFILE_MAX_AGE_MS} from '../src/signed-profile.mjs';

// Disposable generated issuer and synthetic profile only. No network or accounts.
const ID='00000000-0000-4000-8000-000000000001',NOW=1800000000000;
const encoder=new TextEncoder(),b64=value=>Buffer.from(value).toString('base64');
const pair=await crypto.subtle.generateKey({name:'RSASSA-PKCS1-v1_5',hash:'SHA-1',modulusLength:2048,publicExponent:new Uint8Array([1,0,1])},true,['sign','verify']);
const key=await crypto.subtle.importKey('spki',await crypto.subtle.exportKey('spki',pair.publicKey),{name:'RSASSA-PKCS1-v1_5',hash:'SHA-1'},false,['verify']);
async function signed(text){const value=b64(encoder.encode(text));return {raw:{properties:[{name:'textures',value,signature:b64(await crypto.subtle.sign('RSASSA-PKCS1-v1_5',pair.privateKey,encoder.encode(value)))}]}};}
const payload=changes=>JSON.stringify({timestamp:NOW,profileId:ID.replaceAll('-',''),profileName:'Fixture',...changes});

test('diagnostics identify internal stages without exposing upstream errors or profile contents',async()=>{
  const badSignature=await signed(payload({}));badSignature.raw.properties[0].signature=b64(new Uint8Array(256));
  const cases=[
    ['validate','Error',undefined,'not-a-uuid',async()=>assert.fail('Invalid UUID must not fetch')],
    ['request','TypeError',undefined,ID,async()=>{throw new TypeError('PRIVATE-FIXTURE-URL-AND-BODY');}],
    ['response','Error',403,ID,async()=>new Response('PRIVATE-FIXTURE-URL-AND-BODY',{status:403})],
    ['reader','AbortError',200,ID,async()=>new Response(new ReadableStream({start(controller){controller.error(new DOMException('PRIVATE-FIXTURE-URL-AND-BODY','AbortError'));}}))],
    ['parse','Error',200,ID,async()=>new Response('{')],
    ['property_shape','Error',200,ID,async()=>Response.json({raw:[]})],
    ['properties_missing','Error',200,ID,async()=>Response.json({raw:{properties:[]}})],
    ['properties_missing','Error',200,ID,async()=>Response.json({raw:{}})],
    ['identity','Error',200,ID,async()=>Response.json({raw:{id:'00000000000040008000000000000002',properties:[]}})],
    ['properties_missing','Error',200,ID,async()=>Response.json({raw:{properties:[{name:'unrelated'}]}})],
    ['property_shape','Error',200,ID,async()=>Response.json({raw:{properties:'invalid'}})],
    ['properties_ambiguous','Error',200,ID,async()=>{const body=await signed(payload({}));body.raw.properties.push(structuredClone(body.raw.properties[0]));return Response.json(body);}],
    ['properties_ambiguous','Error',200,ID,async()=>Response.json({raw:{properties:Array(17).fill({name:'textures'})}})],
    ['value_encoding','Error',200,ID,async()=>Response.json({raw:{properties:[{name:'textures',value:'invalid',signature:'AA=='}]}})],
    ['signature_encoding','Error',200,ID,async()=>{const body=await signed(payload({}));delete body.raw.properties[0].signature;return Response.json(body);}],
    ['signature','Error',200,ID,async()=>Response.json(badSignature)],
    ['payload','Error',200,ID,async()=>Response.json(await signed('{'))],
    ['freshness','Error',200,ID,async()=>Response.json(await signed(payload({timestamp:NOW-PROFILE_MAX_AGE_MS})))],
    ['identity','Error',200,ID,async()=>Response.json(await signed(payload({profileId:'00000000000040008000000000000002'})))]
  ];
  for(const [stage,name,status,uuid,fetcher] of cases){
    await assert.rejects(loadSignedProfile(uuid,{clock:()=>NOW,keys:[key],fetcher}),error=>{
      assert.equal(error.signedProfileStage,stage);assert.equal(error.signedProfileError,name);assert.equal(error.httpStatus,status);
      assert.ok(['signed_profile_invalid','signed_profile_unavailable'].includes(error.message));
      assert.equal(error.cause,undefined);assert.ok(!error.stack.includes('PRIVATE-FIXTURE'));assert.ok(!JSON.stringify(error).includes('PRIVATE-FIXTURE'));
      assert.deepEqual(Object.keys(error).sort(),(status===undefined?['signedProfileStage','signedProfileError']:['signedProfileStage','signedProfileError','httpStatus']).sort());return true;
    });
  }
});

test('unrecognized error names and invalid status values cannot enter diagnostic fields',async()=>{
  const secret=new Error('PRIVATE-FIXTURE-URL-AND-BODY');secret.name='PRIVATE-FIXTURE-NAME';
  await assert.rejects(loadSignedProfile(ID,{clock:()=>NOW,keys:[key],fetcher:async()=>{throw secret;}}),error=>error.signedProfileStage==='request'&&error.signedProfileError==='Error'&&error.httpStatus===undefined&&!JSON.stringify(error).includes('PRIVATE-FIXTURE'));
  for(const status of [0,99,600,NaN,Infinity,'403'])await assert.rejects(loadSignedProfile(ID,{clock:()=>NOW,keys:[key],fetcher:async()=>({status})}),error=>error.signedProfileStage==='response'&&error.httpStatus===undefined);
});
