import test from 'node:test';
import assert from 'node:assert/strict';
import {createHash,generateKeyPairSync,sign} from 'node:crypto';
import {buildSnapshot} from '../../tools/relay/update-public-keys.mjs';
import {SNAPSHOT_SOURCE,SNAPSHOT_URL,SNAPSHOT_MAX_AGE_MS,validateSnapshot,loadSnapshot,mayUseSnapshot} from '../src/trust-snapshot.mjs';

const NOW=1797400000000;
const playerPair=generateKeyPairSync('rsa',{modulusLength:2048}),propertyPair=generateKeyPairSync('rsa',{modulusLength:2048});
const publicKey=playerPair.publicKey.export({type:'spki',format:'der'}).toString('base64');
const replacement=propertyPair.publicKey.export({type:'spki',format:'der'}).toString('base64');
const sha=value=>createHash('sha256').update(value).digest('hex');
const imports=values=>Promise.all(values.map(value=>crypto.subtle.importKey('spki',Buffer.from(value,'base64'),{name:'RSASSA-PKCS1-v1_5',hash:'SHA-1'},false,['verify'])));
const clone=value=>structuredClone(value);
const snapshot=(at=NOW-1000,keys=[publicKey],propertyKeys=[replacement])=>buildSnapshot(Buffer.from(JSON.stringify({playerCertificateKeys:keys.map(value=>({publicKey:value})),profilePropertyKeys:propertyKeys.map(value=>({publicKey:value}))})),at);
const validate=(body,options={})=>validateSnapshot(body,{now:NOW,importKeys:imports,...options});

test('dated snapshot preserves public issuer keys and reuses the real verify-only importer',async()=>{
  const body=await snapshot(),result=await validate(body);assert.equal(result.source,'mirror');assert.equal(result.observedAt,NOW-1000);assert.equal(result.notAfter,NOW-1000+SNAPSHOT_MAX_AGE_MS);assert.deepEqual(result.publicKeys,[publicKey]);assert.deepEqual(result.propertyPublicKeys,[replacement]);assert.equal(result.values[0].algorithm.hash.name,'SHA-1');assert.equal(result.values[0].algorithm.modulusLength,2048);assert.deepEqual(result.values[0].usages,['verify']);assert.ok(Object.isFrozen(result)&&Object.isFrozen(result.values)&&Object.isFrozen(result.publicKeys)&&Object.isFrozen(result.propertyValues)&&Object.isFrozen(result.propertyPublicKeys));
});

test('exact schema, official source and canonical public SPKI digest are mandatory',async()=>{
  const original=await snapshot();
  for(const change of [b=>b.extra=true,b=>delete b.schema,b=>b.schema=1,b=>b.source='https://attacker.invalid/publickeys',b=>b.registrySha256='A'.repeat(64),b=>b.playerCertificateKeys[0].extra=true,b=>b.playerCertificateKeys[0].publicKey='AA==',b=>b.playerCertificateKeys[0].publicKey=publicKey+'=',b=>b.playerCertificateKeys[0].sha256='0'.repeat(64),b=>b.playerCertificateKeys.push(clone(b.playerCertificateKeys[0])),b=>b.playerCertificateKeys=[],b=>b.playerCertificateKeys=Array(9).fill(b.playerCertificateKeys[0]),b=>delete b.profilePropertyKeys,b=>b.profilePropertyKeys=[],b=>b.profilePropertyKeys=Array(9).fill(b.profilePropertyKeys[0]),b=>b.profilePropertyKeys[0].extra=true,b=>b.profilePropertyKeys[0].publicKey='AA==',b=>b.profilePropertyKeys[0].sha256='0'.repeat(64),b=>b.profilePropertyKeys.push(clone(b.profilePropertyKeys[0]))]){const body=clone(original);change(body);await assert.rejects(validate(body));}
  const ec=generateKeyPairSync('ec',{namedCurve:'prime256v1'}).publicKey.export({type:'spki',format:'der'});const body=clone(original);body.playerCertificateKeys=[{publicKey:ec.toString('base64'),sha256:sha(ec)}];await assert.rejects(validate(body));
  const privateDer=generateKeyPairSync('rsa',{modulusLength:2048}).privateKey.export({type:'pkcs8',format:'der'});body.playerCertificateKeys=[{publicKey:privateDer.toString('base64'),sha256:sha(privateDer)}];await assert.rejects(validate(body));
});

test('expired, future, malformed numeric dates and extended deadlines fail closed',async()=>{
  const original=await snapshot();
  for(const change of [b=>b.observedAt=NOW+1,b=>b.observedAt=NaN,b=>b.observedAt=Infinity,b=>b.observedAt=1.5,b=>b.observedAt=-1,b=>b.observedAt=Number.MAX_SAFE_INTEGER+1,b=>b.notAfter++,b=>b.notAfter=Infinity,b=>b.notAfter=NOW]){const body=clone(original);change(body);await assert.rejects(validate(body));}
  await assert.rejects(validate(original,{now:original.notAfter}));await assert.rejects(validate(original,{now:original.notAfter+1}));await assert.rejects(validate(original,{minimumObservedAt:original.observedAt+1}));await assert.rejects(validate(original,{minimumObservedAt:NaN}));await assert.rejects(validate(original,{now:NaN}));await validate(original,{minimumObservedAt:original.observedAt,now:original.notAfter-1});
});

test('rotation replaces rather than merges and cannot roll back an authoritative observation',async()=>{
  const old=await snapshot(NOW-2000,[publicKey],[replacement]),rotated=await snapshot(NOW-1000,[replacement],[publicKey]);
  const result=await validate(rotated,{minimumObservedAt:NOW-1500});assert.deepEqual(result.publicKeys,[replacement]);assert.deepEqual(result.propertyPublicKeys,[publicKey]);assert.ok(!result.publicKeys.includes(publicKey));assert.ok(!result.propertyPublicKeys.includes(replacement));await assert.rejects(validate(old,{minimumObservedAt:NOW-1500}));
});

test('profile-property and player-certificate issuers cannot verify each other by category mixing',async()=>{
  const result=await validate(await snapshot()),bytes=Buffer.from('disposable signed public property fixture');
  const propertySignature=sign('SHA1',bytes,propertyPair.privateKey),playerSignature=sign('SHA1',bytes,playerPair.privateKey);
  assert.equal(await crypto.subtle.verify('RSASSA-PKCS1-v1_5',result.propertyValues[0],propertySignature,bytes),true);
  assert.equal(await crypto.subtle.verify('RSASSA-PKCS1-v1_5',result.values[0],propertySignature,bytes),false);
  assert.equal(await crypto.subtle.verify('RSASSA-PKCS1-v1_5',result.values[0],playerSignature,bytes),true);
  assert.equal(await crypto.subtle.verify('RSASSA-PKCS1-v1_5',result.propertyValues[0],playerSignature,bytes),false);
});

test('importer results must remain public SHA-1 RSA2048-4096 verification keys',async()=>{
  const original=await snapshot();
  for(const result of [[],null,[{type:'private'}],[{type:'public',algorithm:{name:'RSA-PSS',hash:{name:'SHA-1'},modulusLength:2048},usages:['verify']}],[{type:'public',algorithm:{name:'RSASSA-PKCS1-v1_5',hash:{name:'SHA-256'},modulusLength:2048},usages:['verify']}],[{type:'public',algorithm:{name:'RSASSA-PKCS1-v1_5',hash:{name:'SHA-1'},modulusLength:1024},usages:['verify']}],[{type:'public',algorithm:{name:'RSASSA-PKCS1-v1_5',hash:{name:'SHA-1'},modulusLength:8192},usages:['verify']}],[{type:'public',algorithm:{name:'RSASSA-PKCS1-v1_5',hash:{name:'SHA-1'},modulusLength:2048},usages:['verify','sign']}]] )await assert.rejects(validate(original,{importKeys:async()=>result}));
});

test('mirror loader fetches exactly the fixed URL and imports a bounded strict body',async()=>{
  const body=await snapshot();let calls=0;const loaded=await loadSnapshot({clock:()=>NOW,importKeys:imports,fetcher:async(url,options)=>{calls++;assert.equal(url,SNAPSHOT_URL);assert.equal(options.redirect,'manual');assert.equal(options.method,'GET');assert.ok(options.signal instanceof AbortSignal);return Response.json(body);}});assert.equal(calls,1);assert.deepEqual(loaded.publicKeys,[publicKey]);
  for(const status of [301,302,303,307,308,403,429,500])await assert.rejects(loadSnapshot({clock:()=>NOW,importKeys:imports,fetcher:async()=>new Response('',{status,headers:{location:'https://attacker.invalid/never'}})}));
});

test('mirror body bounds, duplicate keys, invalid UTF-8 and post-fetch expiry fail closed',async()=>{
  const original=await snapshot(),json=JSON.stringify(original);
  for(const response of [new Response(json,{headers:{'content-length':'32769'}}),new Response('x'.repeat(32769)),new Response(json.replace('"schema":2','"schema":2,"schema":2')),new Response(new Uint8Array([255])),new Response('{')])await assert.rejects(loadSnapshot({clock:()=>NOW,importKeys:imports,fetcher:async()=>response}));
  await assert.rejects(loadSnapshot({clock:()=>original.notAfter,importKeys:imports,fetcher:async()=>Response.json(original)}));
  let pulls=0;const response=new Response(new ReadableStream({pull(controller){pulls++;controller.enqueue(new Uint8Array(20000));}}));await assert.rejects(loadSnapshot({clock:()=>NOW,importKeys:imports,fetcher:async()=>response}));assert.ok(pulls<=4,'Stops consuming an oversized stream promptly');
});

test('only upstream availability errors permit fallback, never redirects or invalid key material',()=>{
  for(const httpStatus of [403,429,500,503,599])assert.equal(mayUseSnapshot({authStage:'trust_fetch',dependencyStage:'response',httpStatus}),true);
  for(const httpStatus of [0,200,301,302,304,400,401,404,499,600,NaN,'403'])assert.equal(mayUseSnapshot({authStage:'trust_fetch',dependencyStage:'response',httpStatus}),false);
  for(const dependencyStage of ['request','reader'])for(const dependencyError of ['TypeError','AbortError','TimeoutError'])assert.equal(mayUseSnapshot({authStage:'trust_fetch',dependencyStage,dependencyError}),true);
  for(const error of [{},{authStage:'trust_import',dependencyStage:'response',httpStatus:403},{authStage:'trust_shape',dependencyStage:'response',httpStatus:403},{authStage:'trust_fetch',dependencyStage:'parse',dependencyError:'SyntaxError'},{authStage:'trust_fetch',dependencyStage:'reader',dependencyError:'Error'},{authStage:'trust_fetch',dependencyStage:'decode',dependencyError:'TypeError'},{authStage:'profile_fetch',dependencyStage:'response',httpStatus:403}])assert.equal(mayUseSnapshot(error),false);
});

test('updater preserves the two official issuer categories and ignores authentication-token keys',async()=>{
  const raw=Buffer.from(JSON.stringify({profilePropertyKeys:[{publicKey:replacement}],authenticationKeys:[{publicKey:'untrusted-other-category'}],playerCertificateKeys:[{publicKey}]}));const body=await buildSnapshot(raw,NOW);assert.equal(body.schema,2);assert.equal(body.source,SNAPSHOT_SOURCE);assert.equal(body.registrySha256,sha(raw));assert.deepEqual(body.playerCertificateKeys,[{publicKey,sha256:sha(Buffer.from(publicKey,'base64'))}]);assert.deepEqual(body.profilePropertyKeys,[{publicKey:replacement,sha256:sha(Buffer.from(replacement,'base64'))}]);assert.equal(body.notAfter,NOW+SNAPSHOT_MAX_AGE_MS);
  for(const rawBody of [{profilePropertyKeys:[{publicKey}]},{playerCertificateKeys:[]},{playerCertificateKeys:Array(9).fill({publicKey})},{playerCertificateKeys:[{publicKey,extra:1}]},{playerCertificateKeys:[{publicKey:'invalid'}]}])await assert.rejects(buildSnapshot(Buffer.from(JSON.stringify(rawBody)),NOW));
  await assert.rejects(buildSnapshot(Buffer.alloc(65537),NOW));const small=generateKeyPairSync('rsa',{modulusLength:1024}).publicKey.export({type:'spki',format:'der'}).toString('base64');await assert.rejects(snapshot(NOW,[small]));await assert.rejects(snapshot(NOW,[publicKey],[small]));
});
