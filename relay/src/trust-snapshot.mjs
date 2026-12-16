import {parseJSON} from './protocol.mjs';

export const SNAPSHOT_SOURCE='https://api.minecraftservices.com/publickeys';
export const SNAPSHOT_URL='https://raw.githubusercontent.com/ryrythebest27/pulse-updates/main/relay/mojang-player-keys.json';
export const SNAPSHOT_MAX_AGE_MS=7*86400000;
const MAX_BYTES=32768;
const HASH=/^[0-9a-f]{64}$/;

function reject(){throw new Error('trust_snapshot_invalid');}
function exact(value,fields){
  if(!value||typeof value!=='object'||Array.isArray(value)||Object.keys(value).length!==fields.length||fields.some(field=>!Object.hasOwn(value,field)))reject();
}
function integer(value){return Number.isSafeInteger(value)&&value>=0&&value<=4102444800000;}
function publicBytes(value){
  if(typeof value!=='string'||!value.length||value.length>2732||value.length%4!==0||!/^(?:[A-Za-z0-9+/]{4})*(?:[A-Za-z0-9+/]{2}==|[A-Za-z0-9+/]{3}=)?$/.test(value))reject();
  const binary=atob(value);if(binary.length<128||binary.length>2048||btoa(binary)!==value)reject();
  return Uint8Array.from(binary,c=>c.charCodeAt(0));
}
async function sha256(bytes){return Array.from(new Uint8Array(await crypto.subtle.digest('SHA-256',bytes)),byte=>byte.toString(16).padStart(2,'0')).join('');}
async function category(rows,importKeys){
  if(!Array.isArray(rows)||rows.length<1||rows.length>8)reject();
  const publicKeys=[],seen=new Set();
  for(const row of rows){
    exact(row,['publicKey','sha256']);const bytes=publicBytes(row.publicKey);
    if(typeof row.sha256!=='string'||!HASH.test(row.sha256)||seen.has(row.publicKey)||await sha256(bytes)!==row.sha256)reject();
    seen.add(row.publicKey);publicKeys.push(row.publicKey);
  }
  const values=await importKeys(publicKeys.slice());
  if(!Array.isArray(values)||values.length!==publicKeys.length)reject();
  for(const key of values)if(key?.type!=='public'||key?.algorithm?.name!=='RSASSA-PKCS1-v1_5'||key?.algorithm?.hash?.name!=='SHA-1'||!Number.isSafeInteger(key.algorithm.modulusLength)||key.algorithm.modulusLength<2048||key.algorithm.modulusLength>4096||key.usages?.length!==1||key.usages[0]!=='verify')reject();
  return {publicKeys:Object.freeze(publicKeys),values:Object.freeze(values.slice())};
}

/** A dated public issuer snapshot. Certificate and profile-property trust stay separate. */
export async function validateSnapshot(body,{now=Date.now(),minimumObservedAt=0,importKeys}={}){
  exact(body,['schema','source','observedAt','notAfter','registrySha256','playerCertificateKeys','profilePropertyKeys']);
  if(body.schema!==2||body.source!==SNAPSHOT_SOURCE||!integer(now)||!integer(minimumObservedAt)||typeof importKeys!=='function'||!integer(body.observedAt)||!integer(body.notAfter)||body.observedAt>now||body.observedAt<minimumObservedAt||body.notAfter-body.observedAt!==SNAPSHOT_MAX_AGE_MS||now>=body.notAfter||typeof body.registrySha256!=='string'||!HASH.test(body.registrySha256))reject();
  const player=await category(body.playerCertificateKeys,importKeys),property=await category(body.profilePropertyKeys,importKeys);
  return Object.freeze({source:'mirror',observedAt:body.observedAt,notAfter:body.notAfter,registrySha256:body.registrySha256,publicKeys:player.publicKeys,values:player.values,propertyPublicKeys:property.publicKeys,propertyValues:property.values});
}

/** Only availability failures permit mirror fallback; malformed content and redirects do not. */
export function mayUseSnapshot(error){
  if(error?.authStage!=='trust_fetch')return false;
  if(error.dependencyStage==='response')return error.httpStatus===403||error.httpStatus===429||Number.isInteger(error.httpStatus)&&error.httpStatus>=500&&error.httpStatus<=599;
  return ['request','reader'].includes(error.dependencyStage)&&['TypeError','AbortError','TimeoutError'].includes(error.dependencyError);
}

/** Fetches one fixed owner-controlled public file. No redirect traversal or arbitrary URLs. */
export async function loadSnapshot({fetcher=globalThis.fetch.bind(globalThis),clock=Date.now,minimumObservedAt=0,importKeys}={}){
  const response=await fetcher(SNAPSHOT_URL,{method:'GET',redirect:'manual',headers:{accept:'application/json'},signal:AbortSignal.timeout(5000)});
  if(response.status!==200||!response.body||Number(response.headers.get('content-length')??0)>MAX_BYTES)throw new Error('trust_snapshot_unavailable');
  const reader=response.body.getReader(),parts=[];let size=0;
  try{for(;;){const {done,value}=await reader.read();if(done)break;size+=value.byteLength;if(size>MAX_BYTES)throw new Error('trust_snapshot_unavailable');parts.push(value);}}finally{await reader.cancel().catch(()=>{});}
  const bytes=new Uint8Array(size);let at=0;for(const part of parts){bytes.set(part,at);at+=part.length;}
  const body=parseJSON(new TextDecoder('utf-8',{fatal:true}).decode(bytes),MAX_BYTES,128);
  return validateSnapshot(body,{now:clock(),minimumObservedAt,importKeys});
}
