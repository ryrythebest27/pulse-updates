import test from 'node:test';
import assert from 'node:assert/strict';
import {loadSignedProfile,SIGNED_PROFILE,PROFILE_MAX_BYTES,PROFILE_MAX_AGE_MS,PROFILE_FUTURE_MS} from '../src/signed-profile.mjs';
import {A,B,signingKeys} from './support.mjs';

// Generated property authority only; no account, live fetch, token or real skin.
const encoder=new TextEncoder();
const compact=A.replaceAll('-','');
const b64=bytes=>Buffer.from(bytes).toString('base64');
let authority;
async function keys(){
  if(!authority)authority=(async()=>{
    const pair=await crypto.subtle.generateKey({name:'RSASSA-PKCS1-v1_5',hash:'SHA-1',modulusLength:2048,publicExponent:new Uint8Array([1,0,1])},true,['sign','verify']);
    const der=await crypto.subtle.exportKey('spki',pair.publicKey);
    return {privateKey:pair.privateKey,publicKey:await crypto.subtle.importKey('spki',der,{name:'RSASSA-PKCS1-v1_5',hash:'SHA-1'},false,['verify'])};
  })();return authority;
}
function fixture(){let at=1800000000000;return {clock:()=>at,advance:ms=>at+=ms};}
async function property(text,{decodedSignature=false}={}){
  const {privateKey}=await keys(),value=b64(encoder.encode(text));
  return {name:'textures',value,signature:b64(await crypto.subtle.sign('RSASSA-PKCS1-v1_5',privateKey,decodedSignature?encoder.encode(text):encoder.encode(value)))};
}
async function body(f,changes={}){
  const payload={timestamp:f.clock(),profileId:compact,profileName:'Amber',signatureRequired:true,textures:{SKIN:{url:'https://example.invalid/never-fetch-this-skin'}},...changes};
  return {decoded:{profileName:'UnsignedSpoof',profileId:B.replaceAll('-','')},raw:{id:compact,name:'Amber',cache:{cached_until:f.clock()+999999999},properties:[await property(JSON.stringify(payload))]}};
}
async function setup(f,response){
  const calls=[],{publicKey}=await keys();
  const fetcher=async(url,options)=>{calls.push({url,options});assert.equal(url,SIGNED_PROFILE+compact);return typeof response==='function'?response():Response.json(response);};
  return {calls,load:()=>loadSignedProfile(A,{fetcher,clock:f.clock,keys:[publicKey]})};
}

test('fixed live-documented API shape verifies only signed name and dated cache horizon; never fetches skins',async()=>{
  const f=fixture(),value=await body(f),s=await setup(f,value);
  assert.deepEqual(await s.load(),{name:'Amber',notAfter:f.clock()+PROFILE_MAX_AGE_MS});assert.equal(s.calls.length,1);
  const options=s.calls[0].options;assert.equal(options.method,'GET');assert.equal(options.redirect,'manual');assert.equal(options.credentials,'omit');assert.deepEqual(options.headers,{accept:'application/json'});assert(options.signal instanceof AbortSignal);
  assert.equal(SIGNED_PROFILE,'https://api.minetools.eu/profile/');assert.equal(PROFILE_MAX_BYTES,65536);
});

test('contradictory unsigned raw identity is rejected; unsigned decoded name never becomes identity',async()=>{
  const f=fixture();for(const changes of [{name:'Spoof'},{id:B.replaceAll('-','')},{name:null},{id:null}]){
    const value=await body(f);Object.assign(value.raw,changes);await assert.rejects((await setup(f,value)).load());
  }
  const value=await body(f);delete value.raw.name;delete value.raw.id;assert.equal((await (await setup(f,value)).load()).name,'Amber');
});

test('only correct property keys and signature-over-base64 verify; player certificate keys are not substituted',async()=>{
  const f=fixture(),value=await body(f),{publicKey}=await keys(),{root}=await signingKeys();
  await assert.rejects(loadSignedProfile(A,{clock:f.clock,keys:[root.publicKey],fetcher:async()=>Response.json(value)}));
  const tampered=structuredClone(value);tampered.raw.properties[0].signature=b64(new Uint8Array(256));await assert.rejects((await setup(f,tampered)).load());
  const wrongMessage=await body(f);wrongMessage.raw.properties[0]=await property(JSON.stringify({timestamp:f.clock(),profileId:compact,profileName:'Amber'}),{decodedSignature:true});await assert.rejects((await setup(f,wrongMessage)).load());
  const signed=structuredClone(value);signed.raw.properties[0].value=b64(encoder.encode(JSON.stringify({timestamp:f.clock(),profileId:compact,profileName:'Spoof'})));await assert.rejects((await setup(f,signed)).load());
  assert.equal((await loadSignedProfile(A,{clock:f.clock,keys:[root.publicKey,publicKey],fetcher:async()=>Response.json(value)})).name,'Amber');
});

test('even correctly signed foreign UUIDs or invalid names cannot authenticate requested identity',async()=>{
  const f=fixture();for(const changes of [{profileId:B.replaceAll('-','')},{profileId:'ABCDEF0123456789ABCDEF0123456789'},{profileId:A},{profileName:''},{profileName:'Name is invalid'},{profileName:'a'.repeat(17)},{profileName:'§Spoof'},{profileName:null}])await assert.rejects((await setup(f,await body(f,changes))).load());
});

test('24h signed expiry and 5min future skew are exact bounds, independent of API cache hints',async()=>{
  const f=fixture();
  assert.equal((await (await setup(f,await body(f,{timestamp:f.clock()-PROFILE_MAX_AGE_MS+1}))).load()).notAfter,f.clock()+1);
  for(const timestamp of [f.clock()-PROFILE_MAX_AGE_MS,f.clock()-PROFILE_MAX_AGE_MS-1,f.clock()+PROFILE_FUTURE_MS+1,-1,'1800000000000',null,4102444800001])await assert.rejects((await setup(f,await body(f,{timestamp}))).load());
  assert.equal((await (await setup(f,await body(f,{timestamp:f.clock()+PROFILE_FUTURE_MS}))).load()).notAfter,f.clock()+PROFILE_FUTURE_MS+PROFILE_MAX_AGE_MS);
  const value=await body(f),{publicKey}=await keys();
  await assert.rejects(loadSignedProfile(A,{clock:f.clock,keys:[publicKey],fetcher:async()=>{f.advance(PROFILE_MAX_AGE_MS);return Response.json(value);}}),'Fetch delay cannot prolong a signed attestation');
});

test('empty, ambiguous or missing signed texture properties fail closed',async()=>{
  const f=fixture();for(const mutate of [v=>v.raw.properties=[],v=>v.raw.properties.push(structuredClone(v.raw.properties[0])),v=>delete v.raw.properties[0].signature,v=>v.raw.properties[0].name='other',v=>v.raw.properties[0].value='AA',v=>v.raw.properties[0].signature='AA==\n',v=>v.raw.properties=Array(17).fill(v.raw.properties[0]),v=>v.raw=[]]){
    const value=await body(f);mutate(value);await assert.rejects((await setup(f,value)).load());
  }
});

test('duplicate/unsafe JSON keys, invalid UTF8 and oversized signed payloads are rejected',async()=>{
  const f=fixture();
  for(const text of ['{"timestamp":1800000000000,"profileId":"'+compact+'","profileName":"Amber","profileName":"Spoof"}',
    '{"timestamp":1800000000000,"profileId":"'+compact+'","profileName":"Amber","__proto__":{}}',
    JSON.stringify({timestamp:f.clock(),profileId:compact,profileName:'Amber',padding:'x'.repeat(17000)})]){
    const value=await body(f);value.raw.properties[0]=await property(text);await assert.rejects((await setup(f,value)).load());
  }
  const value=await body(f),{privateKey}=await keys(),badValue=b64(Uint8Array.of(0xff));value.raw.properties[0]={name:'textures',value:badValue,signature:b64(await crypto.subtle.sign('RSASSA-PKCS1-v1_5',privateKey,encoder.encode(badValue)))};await assert.rejects((await setup(f,value)).load());
  for(const text of ['', '{"raw":{},"raw":{}}', '{"__proto__":{},"raw":{}}', '{"raw":'])await assert.rejects((await setup(f,()=>new Response(text))).load());
});

test('redirects, failed HTTP and changed response URL never produce a name or secondary request',async()=>{
  const f=fixture();for(const status of [301,302,307,308,403,404,429,500]){
    const s=await setup(f,()=>new Response('No profile',{status,headers:{location:'https://example.invalid/untrusted'}}));await assert.rejects(s.load());assert.equal(s.calls.length,1);
  }
  const value=await body(f),response=Response.json(value);Object.defineProperty(response,'url',{value:'https://example.invalid/redirected'});await assert.rejects((await setup(f,()=>response)).load());
});

test('declared and streaming byte bounds reject oversized responses and cancel the reader',async()=>{
  const f=fixture();for(const length of [String(PROFILE_MAX_BYTES+1),'NaN','-1','1e9'])await assert.rejects((await setup(f,()=>new Response('{}',{headers:{'content-length':length}}))).load());
  let cancelled=false;
  const stream=new ReadableStream({start(controller){controller.enqueue(new Uint8Array(PROFILE_MAX_BYTES));controller.enqueue(new Uint8Array(1));},cancel(){cancelled=true;}});
  await assert.rejects((await setup(f,()=>new Response(stream))).load());assert.equal(cancelled,true);
});

test('invalid UUID, keys and clocks reject before any fetch; no caller-selected URL is accepted',async()=>{
  const f=fixture(),{publicKey}=await keys();let fetched=0;
  const fetcher=()=>{fetched++;return Response.json({});};
  for(const id of ['AAAAAAAA-AAAA-4AAA-8AAA-AAAAAAAAAAAA',compact,'Amber','../user','https://example.invalid',null])await assert.rejects(loadSignedProfile(id,{fetcher,clock:f.clock,keys:[publicKey]}));
  for(const invalid of [[],null,Array(9).fill(publicKey),[{type:'private'}]])await assert.rejects(loadSignedProfile(A,{fetcher,clock:f.clock,keys:invalid}));
  for(const clock of [()=>NaN,()=>-1,()=>Infinity,()=>4102444800001])await assert.rejects(loadSignedProfile(A,{fetcher,clock,keys:[publicKey]}));
  assert.equal(fetched,0,'Invalid input must fail before requesting even the fixed API');
});

test('default Worker fetch is bound to the global receiver',async()=>{
  const f=fixture(),value=await body(f),{publicKey}=await keys(),original=globalThis.fetch;let called=0;
  globalThis.fetch=function(url,options){assert.equal(this,globalThis);assert.equal(url,SIGNED_PROFILE+compact);assert.equal(options.redirect,'manual');called++;return Promise.resolve(Response.json(value));};
  try{assert.deepEqual(await loadSignedProfile(A,{clock:f.clock,keys:[publicKey]}),{name:'Amber',notAfter:f.clock()+PROFILE_MAX_AGE_MS});assert.equal(called,1);}finally{globalThis.fetch=original;}
});
