import {UUID,NAME,parseJSON} from './protocol.mjs';

// Public API documentation: https://api.minetools.eu/profile/
// Only the raw Mojang signature authenticates a name. MineTools' decoded/cache
// fields, texture URLs and images are never used as identity or fetched.
export const SIGNED_PROFILE='https://api.minetools.eu/profile/';
export const PROFILE_MAX_BYTES=65536;
export const PROFILE_MAX_AGE_MS=86400000;
export const PROFILE_FUTURE_MS=300000;
const VALUE_MAX_BYTES=16384;
const encoder=new TextEncoder();

function reject(){throw new Error('signed_profile_invalid');}
function object(value){return value!==null&&typeof value==='object'&&!Array.isArray(value);}
function now(clock){const value=clock();if(!Number.isSafeInteger(value)||value<0||value>4102444800000)reject();return value;}
function decoded(value,max){
  if(typeof value!=='string'||!value.length||value.length>Math.ceil(max/3)*4||value.length%4!==0||!/^(?:[A-Za-z0-9+/]{4})*(?:[A-Za-z0-9+/]{2}==|[A-Za-z0-9+/]{3}=)?$/.test(value))reject();
  const binary=atob(value);if(binary.length>max||btoa(binary)!==value)reject();
  return Uint8Array.from(binary,c=>c.charCodeAt(0));
}
function publicKeys(keys){
  if(!Array.isArray(keys)||keys.length<1||keys.length>8)reject();
  for(const key of keys)if(key?.type!=='public'||key?.algorithm?.name!=='RSASSA-PKCS1-v1_5'||key?.algorithm?.hash?.name!=='SHA-1'||!Number.isSafeInteger(key.algorithm.modulusLength)||key.algorithm.modulusLength<2048||key.algorithm.modulusLength>4096||key.usages?.length!==1||key.usages[0]!=='verify')reject();
  return keys.slice();
}
function fresh(payload,clock){
  const at=now(clock);
  if(!Number.isSafeInteger(payload.timestamp)||payload.timestamp<0||payload.timestamp>4102444800000||payload.timestamp>at+PROFILE_FUTURE_MS||at>=payload.timestamp+PROFILE_MAX_AGE_MS)reject();
}

/** keys MUST be the separately imported Mojang profilePropertyKeys, never the
 * player-certificate issuer list. This loader neither imports keys nor persists
 * responses. The caller must cap its name cache at returned notAfter. */
export async function loadSignedProfile(uuid,{fetcher=globalThis.fetch.bind(globalThis),clock=Date.now,keys}={}){
  let stage='validate',httpStatus;
  try{
  if(typeof uuid!=='string'||!UUID.test(uuid)||typeof fetcher!=='function'||typeof clock!=='function')reject();
  now(clock);const trusted=publicKeys(keys),compact=uuid.replaceAll('-',''),url=SIGNED_PROFILE+compact;
  stage='request';
  const response=await fetcher(url,{method:'GET',redirect:'manual',credentials:'omit',headers:{accept:'application/json'},signal:AbortSignal.timeout(5000)});
  stage='response';if(Number.isInteger(response?.status)&&response.status>=100&&response.status<=599)httpStatus=response.status;
  if(response?.status!==200||response.redirected||response.url&&response.url!==url||!response.body)throw new Error('signed_profile_unavailable');
  const length=response.headers.get('content-length');
  if(length!==null&&(!/^[0-9]+$/.test(length)||Number(length)>PROFILE_MAX_BYTES))throw new Error('signed_profile_unavailable');
  stage='reader';const reader=response.body.getReader(),parts=[];let size=0;
  try{
    for(;;){const {done,value}=await reader.read();if(done)break;if(!(value instanceof Uint8Array)||value.byteLength>PROFILE_MAX_BYTES-size)throw new Error('signed_profile_unavailable');size+=value.byteLength;parts.push(value);}
  }finally{await reader.cancel().catch(()=>{});}
  const bytes=new Uint8Array(size);let offset=0;for(const part of parts){bytes.set(part,offset);offset+=part.length;}
  stage='parse';const body=parseJSON(new TextDecoder('utf-8',{fatal:true}).decode(bytes),PROFILE_MAX_BYTES,1024);
  stage='property_shape';if(!object(body)||!object(body.raw))reject();
  stage='identity';if(Object.hasOwn(body.raw,'id')&&body.raw.id!==compact)reject();
  stage='properties_missing';if(!Object.hasOwn(body.raw,'properties')||body.raw.properties===null||Array.isArray(body.raw.properties)&&body.raw.properties.length===0)reject();
  stage='property_shape';if(!Array.isArray(body.raw.properties))reject();
  stage='properties_ambiguous';if(body.raw.properties.length>16)reject();
  const textures=body.raw.properties.filter(row=>object(row)&&row.name==='textures');
  stage='properties_missing';if(textures.length===0)reject();
  stage='properties_ambiguous';if(textures.length!==1)reject();
  const property=textures[0];stage='value_encoding';const value=decoded(property.value,VALUE_MAX_BYTES);
  stage='signature_encoding';const signature=decoded(property.signature,512);
  stage='signature';let verified=false;for(const key of trusted)if(await crypto.subtle.verify('RSASSA-PKCS1-v1_5',key,signature,encoder.encode(property.value))){verified=true;break;}
  if(!verified)reject();
  stage='payload';const payload=parseJSON(new TextDecoder('utf-8',{fatal:true}).decode(value),VALUE_MAX_BYTES,256);
  stage='identity';
  if(!object(payload)||payload.profileId!==compact||typeof payload.profileName!=='string'||!NAME.test(payload.profileName))reject();
  stage='freshness';fresh(payload,clock);
  stage='identity';
  if(Object.hasOwn(body.raw,'name')&&body.raw.name!==payload.profileName)reject();
  // Check time after all asynchronous verification before returning the signed
  // attestation. Neither an API cache hint nor fetch time can extend its life.
  stage='freshness';fresh(payload,clock);
  return {name:payload.profileName,notAfter:payload.timestamp+PROFILE_MAX_AGE_MS};
  }catch(error){
    const failure=new Error(error?.message==='signed_profile_unavailable'?'signed_profile_unavailable':'signed_profile_invalid');
    failure.signedProfileStage=['validate','request','response','reader','parse','property_shape','properties_missing','properties_ambiguous','value_encoding','signature_encoding','signature','payload','freshness','identity'].includes(stage)?stage:'validate';
    failure.signedProfileError=['TypeError','TimeoutError','AbortError','SyntaxError','RangeError','Error'].includes(error?.name)?error.name:'Error';
    if(httpStatus!==undefined)failure.httpStatus=httpStatus;
    throw failure;
  }
}
