import test from 'node:test';
import assert from 'node:assert/strict';
import {createHash} from 'node:crypto';
import {IdentityVerifier,PUBLIC_KEYS,PROFILE,base64,nonce} from '../src/identity.mjs';
import {SIGNED_PROFILE,PROFILE_MAX_AGE_MS} from '../src/signed-profile.mjs';
import {SNAPSHOT_SOURCE,SNAPSHOT_URL,SNAPSHOT_MAX_AGE_MS} from '../src/trust-snapshot.mjs';
import {A,memory,signingKeys,authPacket} from './support.mjs';

const digest=data=>createHash('sha256').update(data).digest('hex');
async function setup(){
  const f=memory(),{rootDer}=await signingKeys();
  const property=await crypto.subtle.generateKey({name:'RSASSA-PKCS1-v1_5',hash:'SHA-1',modulusLength:2048,publicExponent:new Uint8Array([1,0,1])},true,['sign','verify']);
  const propertyDer=new Uint8Array(await crypto.subtle.exportKey('spki',property.publicKey));
  const row=der=>({publicKey:base64(der),sha256:digest(der)});
  const snapshot={schema:2,source:SNAPSHOT_SOURCE,observedAt:f.clock(),notAfter:f.clock()+SNAPSHOT_MAX_AGE_MS,registrySha256:'a'.repeat(64),playerCertificateKeys:[row(rootDer)],profilePropertyKeys:[row(propertyDer)]};
  const timestamp=f.clock()-PROFILE_MAX_AGE_MS+1800000;
  const value=base64(new TextEncoder().encode(JSON.stringify({profileId:A.replaceAll('-',''),profileName:'Amber',timestamp,textures:{SKIN:{url:'https://example.invalid/never-fetch'}}})));
  const signature=base64(new Uint8Array(await crypto.subtle.sign('RSASSA-PKCS1-v1_5',property.privateKey,new TextEncoder().encode(value))));
  let officialProfile=()=>new Response('Unavailable',{status:403});
  const raw={id:A.replaceAll('-',''),name:'Amber',properties:[{name:'textures',value,signature}]},calls=[];
  const fetcher=async(url,options)=>{calls.push(url);assert.equal(options.redirect,'manual');if(url===PUBLIC_KEYS)return new Response('Unavailable',{status:403});if(url===SNAPSHOT_URL)return Response.json(snapshot);if(url===PROFILE+A.replaceAll('-',''))return officialProfile();if(url===SIGNED_PROFILE+A.replaceAll('-',''))return Response.json({raw,decoded:{profileName:'Not trusted'}});assert.fail('Unexpected fetch destination');};
  const verifier=new IdentityVerifier(f.store,{fetcher,clock:f.clock});
  const authenticate=async()=>{const challenge={nonce:nonce(),expires:f.clock()+60000};return verifier.verify(await authPacket(A,challenge,f.clock()+3600000),challenge);};
  return {...f,calls,raw,verifier,authenticate,notAfter:timestamp+PROFILE_MAX_AGE_MS,setOfficialProfile:fn=>officialProfile=fn};
}

test('real verifier authenticates certificate and signed name through availability fallbacks without extending the attestation cache',async()=>{
  const f=await setup();assert.equal((await f.authenticate()).name,'Amber');
  assert.deepEqual(f.calls,[PUBLIC_KEYS,SNAPSHOT_URL,PROFILE+A.replaceAll('-',''),SIGNED_PROFILE+A.replaceAll('-','')]);
  assert.equal(f.store.profile(A,f.clock()).expires,f.notAfter);
  f.advance(1799999);assert.equal((await f.authenticate()).name,'Amber');assert.equal(f.calls.length,4);
  f.advance(1);await assert.rejects(f.authenticate(),error=>error.authStage==='profile_signed_fetch');assert.equal(f.store.profile(A,f.clock()),null);
});

test('a successful official response with wrong UUID cannot select the signed-profile fallback',async()=>{
  const f=await setup();f.setOfficialProfile(()=>Response.json({id:'b'.repeat(32),name:'Amber'}));
  await assert.rejects(f.authenticate(),error=>error.authStage==='profile_validate');
  assert.equal(f.calls.some(url=>url.startsWith(SIGNED_PROFILE)),false);assert.equal(f.store.profile(A,f.clock()),null);
});

test('signed profile tampering cannot create a name cache after the genuine player proof',async()=>{
  const f=await setup();f.raw.properties[0].signature='AA==';
  await assert.rejects(f.authenticate(),error=>error.authStage==='profile_signed_fetch');
  assert.equal(f.store.profile(A,f.clock()),null);
});
