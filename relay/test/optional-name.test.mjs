import test from 'node:test';
import assert from 'node:assert/strict';
import {IdentityVerifier,PUBLIC_KEYS,PROFILE,base64,nonce} from '../src/identity.mjs';
import {SIGNED_PROFILE,PROFILE_MAX_AGE_MS} from '../src/signed-profile.mjs';
import {A,B,memory,signingKeys,authPacket} from './support.mjs';

// Generated issuers and in-memory fetches only. No account or network access.
async function setup(){
  const f=memory(),{rootDer}=await signingKeys();
  const property=await crypto.subtle.generateKey({name:'RSASSA-PKCS1-v1_5',hash:'SHA-1',modulusLength:2048,publicExponent:new Uint8Array([1,0,1])},true,['sign','verify']);
  const propertyDer=new Uint8Array(await crypto.subtle.exportKey('spki',property.publicKey));
  let primary=()=>new Response('Unavailable',{status:403}),secondary=()=>Response.json({raw:{id:A.replaceAll('-',''),properties:[]}});const calls=[];
  const fetcher=async url=>{calls.push(url);if(url===PUBLIC_KEYS)return Response.json({playerCertificateKeys:[{publicKey:base64(rootDer)}],profilePropertyKeys:[{publicKey:base64(propertyDer)}]});if(url===PROFILE+A.replaceAll('-',''))return primary();if(url===SIGNED_PROFILE+A.replaceAll('-',''))return secondary();assert.fail('Unexpected isolated destination');};
  const verifier=new IdentityVerifier(f.store,{fetcher,clock:f.clock});
  const authenticate=async overrides=>{const challenge={nonce:nonce(),expires:f.clock()+60000};return verifier.verify(await authPacket(A,challenge,f.clock()+3600000,overrides),challenge);};
  const signed=async(changes={},rawChanges={})=>{const value=base64(new TextEncoder().encode(JSON.stringify({timestamp:f.clock(),profileId:A.replaceAll('-',''),profileName:'Amber',...changes})));return {raw:{id:A.replaceAll('-',''),name:'Amber',properties:[{name:'textures',value,signature:base64(new Uint8Array(await crypto.subtle.sign('RSASSA-PKCS1-v1_5',property.privateKey,new TextEncoder().encode(value))))}],...rawChanges}};};
  return {...f,calls,verifier,authenticate,signed,setPrimary:value=>primary=value,setSecondary:value=>secondary=value};
}

test('verified UUID without public name properties receives only a deterministic display label for at most60seconds',async()=>{
  const f=await setup(),expected='p_'+A.replaceAll('-','').slice(0,14),result=await f.authenticate();
  assert.equal(result.uuid,A);assert.equal(result.name,expected);assert.equal(result.name.length,16);assert.notEqual(result.name,'Amber');assert.equal(f.store.profile(A,f.clock()).expires,f.clock()+60000);
  const calls=f.calls.length;f.setPrimary(()=>Response.json({id:A.replaceAll('-',''),name:'Amber'}));
  f.advance(59999);assert.equal((await f.authenticate()).name,expected);assert.equal(f.calls.length,calls);
  f.advance(1);assert.equal((await f.authenticate()).name,'Amber');assert.equal(f.calls.length,calls+1);assert.equal(f.calls.at(-1),PROFILE+A.replaceAll('-',''));
});

test('only signed-profile transport/403/429/5xx availability failures permit the UUID label',async()=>{
  for(const status of [403,429,500,503,599]){const f=await setup();f.setSecondary(()=>new Response('Unavailable',{status}));assert.equal((await f.authenticate()).name,'p_'+A.replaceAll('-','').slice(0,14));}
  for(const name of ['TypeError','AbortError','TimeoutError']){const f=await setup();f.setSecondary(()=>{const error=new Error('isolated transport failure');error.name=name;throw error;});assert.equal((await f.authenticate()).name,'p_'+A.replaceAll('-','').slice(0,14));}
  for(const status of [301,302,400,401,404]){const f=await setup();f.setSecondary(()=>new Response('Unavailable',{status}));await assert.rejects(f.authenticate(),error=>error.authStage==='profile_signed_fetch');assert.equal(f.store.profile(A,f.clock()),null);}
});

test('bad signed profiles, foreign identity, stale attestations and malformed records cannot select a label',async()=>{
  for(const change of ['signature','foreignPayload','foreignRaw','foreignRawEmpty','stale','encoding','ambiguous','malformed']){
    const f=await setup();let body=await f.signed();
    if(change==='signature')body.raw.properties[0].signature=base64(new Uint8Array(256));
    if(change==='foreignPayload')body=await f.signed({profileId:B.replaceAll('-','')});
    if(change==='foreignRaw')body.raw.id=B.replaceAll('-','');
    if(change==='foreignRawEmpty'){body.raw.id=B.replaceAll('-','');body.raw.properties=[];}
    if(change==='stale')body=await f.signed({timestamp:f.clock()-PROFILE_MAX_AGE_MS});
    if(change==='encoding')body.raw.properties[0].value='invalid';
    if(change==='ambiguous')body.raw.properties.push(structuredClone(body.raw.properties[0]));
    f.setSecondary(()=>change==='malformed'?new Response('{'):Response.json(body));
    await assert.rejects(f.authenticate(),error=>error.authStage==='profile_signed_fetch',change);assert.equal(f.store.profile(A,f.clock()),null,change);
  }
});

test('invalid certificate or nonce proof still fails before any optional-name lookup',async()=>{
  for(const overrides of [{keySig:'AA=='},{sig:'AA=='},{keyExpires:0}]){const f=await setup();await assert.rejects(f.authenticate(overrides));assert.ok(!f.calls.some(url=>url.startsWith(PROFILE)||url.startsWith(SIGNED_PROFILE)));assert.equal(f.store.profile(A,f.clock()),null);}
});

test('malformed successful official UUID/name responses never switch to an optional name',async()=>{
  for(const body of [{id:B.replaceAll('-',''),name:'Amber'},{id:A.replaceAll('-',''),name:'invalid name'},{}]){const f=await setup();f.setPrimary(()=>Response.json(body));await assert.rejects(f.authenticate(),error=>error.authStage==='profile_validate');assert.ok(!f.calls.some(url=>url.startsWith(SIGNED_PROFILE)));assert.equal(f.store.profile(A,f.clock()),null);}
});
