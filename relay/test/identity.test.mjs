import test from 'node:test';
import assert from 'node:assert/strict';
import {IdentityVerifier,PUBLIC_KEYS,PROFILE,nonce} from '../src/identity.mjs';
import {SNAPSHOT_URL} from '../src/trust-snapshot.mjs';
import {A,B,memory,authPacket,realIdentity} from './support.mjs';

test('default fetch preserves the Worker global receiver',async()=>{
  const original=globalThis.fetch,seed=memory();const setup=await realIdentity(seed);await setup.verifier.trust();const publicKeys=JSON.parse(seed.store.meta('trust').value).publicKeys;
  globalThis.fetch=function(url){assert.equal(this,globalThis,'Worker host fetch requires its global receiver');assert.equal(url,PUBLIC_KEYS);return Promise.resolve(Response.json({playerCertificateKeys:publicKeys.map(publicKey=>({publicKey}))}));};
  try{const f=memory(),verifier=new IdentityVerifier(f.store,{clock:f.clock});assert.equal((await verifier.trust()).length,publicKeys.length);}finally{globalThis.fetch=original;}
});

test('real-form 4096-bit Mojang issuer / 2048-bit player certificate authenticates challenge and caches bounded public identities',async()=>{
  const f=memory(),{verifier,calls}=await realIdentity(f);const challenge={nonce:nonce(),expires:f.clock()+60000},packet=await authPacket(A,challenge,f.clock()+3600000);const identity=await verifier.verify(packet,challenge);assert.deepEqual(identity,{uuid:A,name:'Amber',keyExpires:packet.keyExpires});assert.equal(calls.length,2);
  const resumed=new IdentityVerifier(f.store,{clock:f.clock,fetcher:()=>{throw new Error('Cached auth must not fetch');}});const second={nonce:nonce(),expires:f.clock()+60000};assert.equal((await resumed.verify(await authPacket(A,second,packet.keyExpires),second)).name,'Amber');
  for(const {url,options} of calls){assert(url===PUBLIC_KEYS||url===PROFILE+A.replaceAll('-',''));assert.equal(options.redirect,'manual');assert.deepEqual(options.headers,{accept:'application/json','user-agent':'PulseRelay/1 (+https://github.com/ryrythebest27/pulse-updates)'});assert(!JSON.stringify(options).toLowerCase().includes('authorization'));}
  assert(!f.sql.content().includes('ignored'));assert(!f.sql.content().includes(packet.sig));assert(!f.sql.content().includes(packet.keySig));
});
test('signed identity cannot be changed or replayed against another nonce',async()=>{
  const f=memory(),{verifier}=await realIdentity(f);const challenge={nonce:nonce(),expires:f.clock()+60000},good=await authPacket(A,challenge,f.clock()+3600000);
  for(const bad of [{...good,uuid:B},{...good,keyExpires:good.keyExpires+1},{...good,keySig:good.sig},{...good,sig:good.keySig},{...good,key:good.key.slice(0,-4)+'AAAA'},{...good,key:'A'.repeat(10000)}])await assert.rejects(verifier.verify(bad,challenge));
  await assert.rejects(verifier.verify(good,{...challenge,nonce:nonce()}));f.advance(60001);await assert.rejects(verifier.verify(good,challenge));
});
test('only playerCertificateKeys are trusted; profile UUID must match and expired certificates fail closed',async()=>{
  let f=memory(),challenge={nonce:nonce(),expires:f.clock()+60000},packet=await authPacket(A,challenge,f.clock()+3600000);let setup=await realIdentity(f,url=>url.startsWith(PROFILE)?Response.json({id:B.replaceAll('-',''),name:'Spoof'}):null);await assert.rejects(setup.verifier.verify(packet,challenge));
  f=memory();setup=await realIdentity(f,url=>url===PUBLIC_KEYS?Response.json({playerCertificateKeys:[],profilePropertyKeys:[{publicKey:packet.key}]}):null);await assert.rejects(setup.verifier.verify(packet,challenge));
  setup=await realIdentity(f);await assert.rejects(setup.verifier.verify({...packet,keyExpires:f.clock()-1},challenge));assert.equal(setup.calls.length,0);
});
test('oversized, redirected and unavailable identity services cannot turn into arbitrary fetch or partial auth',async()=>{
  const f=memory(),challenge={nonce:nonce(),expires:f.clock()+60000},packet=await authPacket(A,challenge,f.clock()+3600000);
  for(const response of [new Response('redirect',{status:302,headers:{location:'https://example.invalid/not-a-trust-key'}}),new Response('error',{status:503}),new Response('{}',{headers:{'content-length':'1000000'}}),Response.json({playerCertificateKeys:Array(9).fill({publicKey:packet.key})})]){const setup=await realIdentity(f,url=>url===PUBLIC_KEYS?response.clone():null);await assert.rejects(setup.verifier.verify(packet,challenge));assert.equal(setup.calls.length,response.status===503?2:1,'Only service unavailability may try the fixed public mirror');assert.equal(setup.calls[0].url,PUBLIC_KEYS);assert.equal(setup.calls[0].options.redirect,'manual');if(response.status===503)assert.equal(setup.calls[1].url,SNAPSHOT_URL);}
  assert.equal(f.store.meta('trust'),null);
});
