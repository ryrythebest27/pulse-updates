import {LIMITS,UUID,NAME,parseJSON} from './protocol.mjs';
export const PUBLIC_KEYS='https://api.minecraftservices.com/publickeys';
export const PROFILE='https://sessionserver.mojang.com/session/minecraft/profile/';
const encoder=new TextEncoder();
export function base64(bytes){let binary='';for(const byte of bytes)binary+=String.fromCharCode(byte);return btoa(binary);}
export function unbase64(value,max){if(typeof value!=='string'||value.length>Math.ceil(max/3)*4||!value.length||value.length%4!==0||!/^(?:[A-Za-z0-9+/]{4})*(?:[A-Za-z0-9+/]{2}==|[A-Za-z0-9+/]{3}=)?$/.test(value))throw new Error('auth');const raw=atob(value);if(raw.length>max||base64(Uint8Array.from(raw,c=>c.charCodeAt(0)))!==value)throw new Error('auth');return Uint8Array.from(raw,c=>c.charCodeAt(0));}
export function certificateBytes(uuid,expires,der){if(!UUID.test(uuid)||!Number.isSafeInteger(expires)||expires<0)throw new Error('auth');const hex=uuid.replaceAll('-',''),bytes=new Uint8Array(24+der.length);for(let i=0;i<16;i++)bytes[i]=parseInt(hex.slice(i*2,i*2+2),16);new DataView(bytes.buffer).setBigInt64(16,BigInt(expires),false);bytes.set(der,24);return bytes;}
export function proofBytes(nonce){return encoder.encode('pulse-relay:v1:'+nonce);}
export function nonce(){return base64(crypto.getRandomValues(new Uint8Array(32))).replaceAll('+','-').replaceAll('/','_').replace(/=+$/,'');}
async function boundedFetch(fetcher,url,max){
  const response=await fetcher(url,{method:'GET',redirect:'error',headers:{accept:'application/json'},signal:AbortSignal.timeout(5000)});if(!response.ok||Number(response.headers.get('content-length')??0)>max||!response.body)throw new Error('identity_unavailable');
  const reader=response.body.getReader();let size=0;const chunks=[];try{for(;;){const {done,value}=await reader.read();if(done)break;size+=value.byteLength;if(size>max)throw new Error('identity_unavailable');chunks.push(value);}}finally{await reader.cancel().catch(()=>{});}
  const bytes=new Uint8Array(size);let at=0;for(const chunk of chunks){bytes.set(chunk,at);at+=chunk.length;}return parseJSON(new TextDecoder('utf-8',{fatal:true}).decode(bytes),max,2048);
}
export class IdentityVerifier {
  constructor(store,{fetcher=fetch,clock=Date.now}={}){this.store=store;this.fetcher=fetcher;this.clock=clock;this.keys=null;this.loading=null;}
  async trust(force=false){
    const now=this.clock();if(this.keys&&now-this.keys.at<LIMITS.cacheMs&&(!force||now-this.keys.at<60000))return this.keys.values;
    const cached=this.store.meta('trust');if(!this.keys&&cached&&now-cached.updated<LIMITS.cacheMs){try{const body=JSON.parse(cached.value);this.keys={at:cached.updated,values:await this.importTrust(body)};if(!force||now-cached.updated<60000)return this.keys.values;}catch{}}
    if(this.loading)return this.loading;
    this.loading=(async()=>{const body=await boundedFetch(this.fetcher,PUBLIC_KEYS,65536);if(!body||!Array.isArray(body.playerCertificateKeys)||!body.playerCertificateKeys.length||body.playerCertificateKeys.length>8)throw new Error('identity_unavailable');const values=body.playerCertificateKeys.map(key=>key?.publicKey);const imported=await this.importTrust(values);this.store.saveMeta('trust',values,now);this.keys={at:now,values:imported};return imported;})();try{return await this.loading;}finally{this.loading=null;}
  }
  async importTrust(values){if(!Array.isArray(values)||values.length<1||values.length>8)throw new Error('auth');const keys=[];for(const value of values){const key=await crypto.subtle.importKey('spki',unbase64(value,2048),{name:'RSASSA-PKCS1-v1_5',hash:'SHA-1'},false,['verify']);if(key.algorithm.modulusLength<2048||key.algorithm.modulusLength>4096)throw new Error('auth');keys.push(key);}return keys;}
  async verify(data,challenge){
    if(!UUID.test(data.uuid)||data.keyExpires<=this.clock()||challenge.expires<=this.clock())throw new Error('auth');
    const der=unbase64(data.key,2048),signature=unbase64(data.keySig,1024),proof=unbase64(data.sig,1024),signed=certificateBytes(data.uuid,data.keyExpires,der);
    let verified=false;for(const key of await this.trust())if(await crypto.subtle.verify('RSASSA-PKCS1-v1_5',key,signature,signed)){verified=true;break;}
    if(!verified){for(const key of await this.trust(true))if(await crypto.subtle.verify('RSASSA-PKCS1-v1_5',key,signature,signed)){verified=true;break;}}
    if(!verified)throw new Error('auth');const key=await crypto.subtle.importKey('spki',der,{name:'RSASSA-PKCS1-v1_5',hash:'SHA-256'},false,['verify']);if(key.algorithm.modulusLength<2048||key.algorithm.modulusLength>4096||!await crypto.subtle.verify('RSASSA-PKCS1-v1_5',key,proof,proofBytes(challenge.nonce)))throw new Error('auth');
    let profile=this.store.profile(data.uuid,this.clock());if(!profile){const body=await boundedFetch(this.fetcher,PROFILE+data.uuid.replaceAll('-',''),16384);if(!body||body.id!==data.uuid.replaceAll('-','')||typeof body.name!=='string'||!NAME.test(body.name))throw new Error('auth');profile={name:body.name};this.store.saveProfile(data.uuid,profile.name,this.clock());}
    if(data.keyExpires<=this.clock()||challenge.expires<=this.clock())throw new Error('auth');return {uuid:data.uuid,name:profile.name,keyExpires:data.keyExpires};
  }
}
