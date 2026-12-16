import test from 'node:test';
import assert from 'node:assert/strict';
import {createHash} from 'node:crypto';
import {IdentityVerifier,PUBLIC_KEYS,PROFILE,nonce,base64,certificateBytes} from '../src/identity.mjs';
import {SNAPSHOT_SOURCE,SNAPSHOT_URL,SNAPSHOT_MAX_AGE_MS} from '../src/trust-snapshot.mjs';
import {LIMITS} from '../src/protocol.mjs';
import {A,memory,signingKeys,authPacket} from './support.mjs';

// Disposable generated issuer/player keys only. Fetches and SQLite are isolated;
// no real account, Minecraft certificate, live network or private fixture file.
const sha256=bytes=>createHash('sha256').update(bytes).digest('hex');
const trustRow=f=>JSON.parse(f.store.meta('trust').value);
const registry=publicKeys=>({playerCertificateKeys:publicKeys.map(publicKey=>({publicKey}))});
async function snapshot(publicKeys,observedAt){
  return {schema:2,source:SNAPSHOT_SOURCE,observedAt,notAfter:observedAt+SNAPSHOT_MAX_AGE_MS,
    registrySha256:sha256(JSON.stringify({...registry(publicKeys),profilePropertyKeys:registry(publicKeys).playerCertificateKeys})),
    playerCertificateKeys:publicKeys.map(publicKey=>({publicKey,sha256:sha256(Buffer.from(publicKey,'base64'))})),
    profilePropertyKeys:publicKeys.map(publicKey=>({publicKey,sha256:sha256(Buffer.from(publicKey,'base64'))}))};
}
async function issuerKey(){
  const pair=await crypto.subtle.generateKey({name:'RSASSA-PKCS1-v1_5',hash:'SHA-1',modulusLength:2048,publicExponent:new Uint8Array([1,0,1])},true,['sign','verify']);
  return {...pair,public:base64(new Uint8Array(await crypto.subtle.exportKey('spki',pair.publicKey)))};
}
async function proof(f,issuer){
  const challenge={nonce:nonce(),expires:f.clock()+60000};
  const packet=await authPacket(A,challenge,f.clock()+3600000);
  if(issuer){const {playerDer}=await signingKeys();packet.keySig=base64(new Uint8Array(await crypto.subtle.sign('RSASSA-PKCS1-v1_5',issuer.privateKey,certificateBytes(A,packet.keyExpires,playerDer))));}
  return {packet,challenge};
}
async function authenticate(verifier,f,issuer){const {packet,challenge}=await proof(f,issuer);return verifier.verify(packet,challenge);}
function wire(f,{official,mirror}){
  const calls=[];
  const fetcher=async(url,options)=>{
    calls.push({url,options});
    assert.equal(options.method,'GET');assert.equal(options.redirect,'manual');assert(options.signal instanceof AbortSignal);
    assert.equal(Object.keys(options.headers).some(key=>key.toLowerCase()==='authorization'),false);
    if(url===PUBLIC_KEYS)return official();
    if(url===SNAPSHOT_URL)return Response.json(await mirror());
    if(url===PROFILE+A.replaceAll('-',''))return Response.json({id:A.replaceAll('-',''),name:'Amber'});
    assert.fail('Unexpected outbound destination in isolated trust test');
  };
  return {calls,fetcher,verifier:new IdentityVerifier(f.store,{fetcher,clock:f.clock})};
}

test('official 403 -> fixed fresh mirror -> profile authenticates a generated certificate and caches v2 public trust',async()=>{
  const f=memory(),{rootDer}=await signingKeys(),publicKey=base64(rootDer),body=await snapshot([publicKey],f.clock()-1000);
  assert.equal(SNAPSHOT_SOURCE,PUBLIC_KEYS);assert.equal(SNAPSHOT_MAX_AGE_MS,7*86400000);
  const {verifier,calls}=wire(f,{official:()=>new Response('Unavailable',{status:403}),mirror:()=>body});
  assert.deepEqual(await authenticate(verifier,f),{uuid:A,name:'Amber',keyExpires:f.clock()+3600000});
  assert.deepEqual(calls.map(c=>c.url),[PUBLIC_KEYS,SNAPSHOT_URL,PROFILE+A.replaceAll('-','')]);
  assert.deepEqual(trustRow(f),{v:2,publicKeys:[publicKey],source:'mirror',observedAt:body.observedAt,notAfter:body.notAfter,authorityAt:0});
  assert.equal(f.store.meta('trust').updated,f.clock());assert.equal(f.store.profile(A,f.clock()).name,'Amber');
  assert.deepEqual(Object.keys(trustRow(f)).sort(),['authorityAt','notAfter','observedAt','publicKeys','source','v']);
});

test('mirror trust resumes without fetching until the 12h cache bound and refresh never extends its dated horizon',async()=>{
  const f=memory(),{rootDer}=await signingKeys(),body=await snapshot([base64(rootDer)],f.clock());
  const setup=wire(f,{official:()=>new Response('Unavailable',{status:403}),mirror:()=>body});
  await authenticate(setup.verifier,f);const initial=setup.calls.length;
  f.advance(LIMITS.cacheMs-1);
  assert.equal((await authenticate(setup.verifier,f)).name,'Amber');
  const resumed=new IdentityVerifier(f.store,{fetcher:()=>assert.fail('Fresh persisted public trust/profile must not refetch'),clock:f.clock});
  assert.equal((await authenticate(resumed,f)).name,'Amber');assert.equal(setup.calls.length,initial);
  f.advance(1);
  assert.equal((await authenticate(setup.verifier,f)).name,'Amber');
  assert.deepEqual(setup.calls.slice(initial).map(c=>c.url),[PUBLIC_KEYS,SNAPSHOT_URL,PROFILE+A.replaceAll('-','')]);
  assert.equal(f.store.meta('trust').updated,f.clock());
  assert.equal(trustRow(f).observedAt,body.observedAt);assert.equal(trustRow(f).notAfter,body.notAfter,'Refreshing does not redates or extend mirror authority');
});

test('mirror notAfter is a hard boundary for both memory and persisted caches even before 12h',async()=>{
  const f=memory(),{rootDer}=await signingKeys(),body=await snapshot([base64(rootDer)],f.clock()-SNAPSHOT_MAX_AGE_MS+60000);
  assert.equal(body.notAfter,f.clock()+60000);
  const setup=wire(f,{official:()=>new Response('Unavailable',{status:403}),mirror:()=>body});
  await authenticate(setup.verifier,f);const frozen=f.store.meta('trust').value;
  f.advance(59999);assert.equal((await authenticate(setup.verifier,f)).name,'Amber');assert.equal(setup.calls.length,3);
  f.advance(1);
  for(const verifier of [setup.verifier,new IdentityVerifier(f.store,{fetcher:setup.fetcher,clock:f.clock})]){
    const before=setup.calls.length;
    await assert.rejects(authenticate(verifier,f),error=>error.message==='auth'&&error.authStage==='trust_fetch');
    assert.deepEqual(setup.calls.slice(before).map(c=>c.url),[PUBLIC_KEYS,SNAPSHOT_URL]);
    assert.equal(f.store.meta('trust').value,frozen,'Expired mirror rejection must not rewrite or renew cached metadata');
  }
});

test('a valid official rotation replaces mirror issuers rather than merging the removed key',async()=>{
  const f=memory(),{rootDer}=await signingKeys(),oldPublic=base64(rootDer),rotated=await issuerKey(),body=await snapshot([oldPublic],f.clock());
  let officialAvailable=false;
  const setup=wire(f,{official:()=>officialAvailable?Response.json(registry([rotated.public])):new Response('Unavailable',{status:403}),mirror:()=>body});
  assert.equal((await authenticate(setup.verifier,f)).name,'Amber');
  f.advance(60001);officialAvailable=true;const before=setup.calls.length;
  assert.equal((await authenticate(setup.verifier,f,rotated)).name,'Amber');
  assert.deepEqual(setup.calls.slice(before).map(c=>c.url),[PUBLIC_KEYS]);
  assert.deepEqual(trustRow(f),{v:2,publicKeys:[rotated.public],source:'official',observedAt:f.clock(),notAfter:f.clock()+LIMITS.cacheMs,authorityAt:f.clock()});
  assert.equal(setup.verifier.keys.values.length,1);assert.equal(setup.verifier.keys.authorityAt,f.clock());
  const afterRotation=setup.calls.length;
  for(const verifier of [setup.verifier,new IdentityVerifier(f.store,{fetcher:setup.fetcher,clock:f.clock})]){
    await assert.rejects(authenticate(verifier,f),error=>error.message==='auth'&&error.authStage==='certificate');
    assert.deepEqual(trustRow(f).publicKeys,[rotated.public]);
  }
  assert.equal(setup.calls.length,afterRotation,'Removed issuer cannot force immediate refetch through the 60s floor');
});

test('expired official cache retains its authority watermark and rejects an older still-fresh mirror after restart',async()=>{
  const f=memory(),{rootDer}=await signingKeys(),publicKey=base64(rootDer),authorityAt=f.clock();
  let available=true,body=await snapshot([publicKey],authorityAt-1);
  const setup=wire(f,{official:()=>available?Response.json(registry([publicKey])):new Response('Unavailable',{status:403}),mirror:()=>body});
  await authenticate(setup.verifier,f);const frozen=f.store.meta('trust').value;
  available=false;f.advance(LIMITS.cacheMs+1);
  assert(body.notAfter>f.clock(),'Mirror is fresh by its own horizon, so rejection proves the authoritative watermark');
  for(const verifier of [setup.verifier,new IdentityVerifier(f.store,{fetcher:setup.fetcher,clock:f.clock})]){
    const before=setup.calls.length;await assert.rejects(authenticate(verifier,f),error=>error.message==='auth'&&error.authStage==='trust_fetch');
    assert.deepEqual(setup.calls.slice(before).map(c=>c.url),[PUBLIC_KEYS,SNAPSHOT_URL]);
    assert.equal(f.store.meta('trust').value,frozen);
  }
  body=await snapshot([publicKey],f.clock());
  assert.equal((await authenticate(new IdentityVerifier(f.store,{fetcher:setup.fetcher,clock:f.clock}),f)).name,'Amber');
  assert.equal(trustRow(f).source,'mirror');assert.equal(trustRow(f).authorityAt,authorityAt,'Newer mirror preserves prior official observation');
});

test('legacy array trust remains usable and its expired timestamp also prevents mirror rollback',async()=>{
  const f=memory(),{rootDer}=await signingKeys(),publicKey=base64(rootDer),authorityAt=f.clock();
  f.store.saveMeta('trust',[publicKey],authorityAt);f.store.saveProfile(A,'Amber',f.clock());
  const body=await snapshot([publicKey],authorityAt-1),setup=wire(f,{official:()=>new Response('Unavailable',{status:403}),mirror:()=>body});
  assert.equal((await authenticate(setup.verifier,f)).name,'Amber');assert.equal(setup.calls.length,0);
  assert.equal(setup.verifier.keys.authorityAt,authorityAt);
  f.advance(LIMITS.cacheMs+1);
  await assert.rejects(authenticate(new IdentityVerifier(f.store,{fetcher:setup.fetcher,clock:f.clock}),f));
  assert.deepEqual(setup.calls.map(c=>c.url),[PUBLIC_KEYS,SNAPSHOT_URL]);assert.deepEqual(trustRow(f),[publicKey]);
});

test('malformed or empty official 200 responses never fall back to mirror or fetch a profile',async()=>{
  const {rootDer}=await signingKeys();
  const cases=[
    ['empty body',()=>new Response('')],['malformed JSON',()=>new Response('{"playerCertificateKeys":')],
    ['missing registry',()=>Response.json({})],['empty registry',()=>Response.json({playerCertificateKeys:[]})],
    ['bad issuer DER',()=>Response.json({playerCertificateKeys:[{publicKey:'AA=='}]})],
    ['oversized declared body',()=>new Response('{}',{headers:{'content-length':'1000000'}})]
  ];
  for(const [label,response] of cases){
    const f=memory(),body=await snapshot([base64(rootDer)],f.clock());
    const setup=wire(f,{official:response,mirror:()=>assert.fail(label+': malformed authoritative content must not select fallback')});
    await assert.rejects(authenticate(setup.verifier,f),undefined,label);
    assert.deepEqual(setup.calls.map(c=>c.url),[PUBLIC_KEYS],label);assert.equal(f.store.meta('trust'),null,label);
  }
});

test('official redirects never follow Location or select an otherwise-valid mirror',async()=>{
  const {rootDer}=await signingKeys();
  for(const status of [301,302,307,308]){
    const f=memory(),body=await snapshot([base64(rootDer)],f.clock());
    const setup=wire(f,{official:()=>new Response('Redirect',{status,headers:{location:SNAPSHOT_URL}}),mirror:()=>assert.fail('A redirect is not an availability fallback')});
    await assert.rejects(authenticate(setup.verifier,f));assert.deepEqual(setup.calls.map(c=>c.url),[PUBLIC_KEYS]);
    assert.equal(f.store.meta('trust'),null);assert.equal(setup.calls[0].options.redirect,'manual');
  }
});
