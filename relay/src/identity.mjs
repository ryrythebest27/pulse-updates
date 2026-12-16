import {LIMITS,UUID,NAME,parseJSON} from './protocol.mjs';
import {loadSnapshot,mayUseSnapshot} from './trust-snapshot.mjs';
import {loadSignedProfile} from './signed-profile.mjs';
export const PUBLIC_KEYS='https://api.minecraftservices.com/publickeys';
export const PROFILE='https://api.minecraftservices.com/minecraft/profile/lookup/';
const encoder=new TextEncoder();
export function base64(bytes){let binary='';for(const byte of bytes)binary+=String.fromCharCode(byte);return btoa(binary);}
export function unbase64(value,max){if(typeof value!=='string'||value.length>Math.ceil(max/3)*4||!value.length||value.length%4!==0||!/^(?:[A-Za-z0-9+/]{4})*(?:[A-Za-z0-9+/]{2}==|[A-Za-z0-9+/]{3}=)?$/.test(value))throw new Error('auth');const raw=atob(value);if(raw.length>max||base64(Uint8Array.from(raw,c=>c.charCodeAt(0)))!==value)throw new Error('auth');return Uint8Array.from(raw,c=>c.charCodeAt(0));}
export function certificateBytes(uuid,expires,der){if(!UUID.test(uuid)||!Number.isSafeInteger(expires)||expires<0)throw new Error('auth');const hex=uuid.replaceAll('-',''),bytes=new Uint8Array(24+der.length);for(let i=0;i<16;i++)bytes[i]=parseInt(hex.slice(i*2,i*2+2),16);new DataView(bytes.buffer).setBigInt64(16,BigInt(expires),false);bytes.set(der,24);return bytes;}
export function proofBytes(nonce){return encoder.encode('pulse-relay:v1:'+nonce);}
export function nonce(){return base64(crypto.getRandomValues(new Uint8Array(32))).replaceAll('+','-').replaceAll('/','_').replace(/=+$/,'');}
async function boundedFetch(fetcher,url,max){
  let stage='timeout';try{
  const signal=AbortSignal.timeout(5000);stage='request';const response=await fetcher(url,{method:'GET',redirect:'manual',headers:{accept:'application/json','user-agent':'PulseRelay/1 (+https://github.com/ryrythebest27/pulse-updates)'},signal});stage='response';if(!response.ok||Number(response.headers.get('content-length')??0)>max||!response.body){const error=new Error('identity_unavailable');error.httpStatus=response.status;throw error;}
  stage='reader';
  const reader=response.body.getReader();let size=0;const chunks=[];try{for(;;){const {done,value}=await reader.read();if(done)break;size+=value.byteLength;if(size>max)throw new Error('identity_unavailable');chunks.push(value);}}finally{await reader.cancel().catch(()=>{});}
  stage='decode';const bytes=new Uint8Array(size);let at=0;for(const chunk of chunks){bytes.set(chunk,at);at+=chunk.length;}const text=new TextDecoder('utf-8',{fatal:true}).decode(bytes);stage='parse';return parseJSON(text,max,2048);
  }catch(error){error.dependencyStage=stage;error.dependencyError=['TypeError','TimeoutError','AbortError','SyntaxError','RangeError'].includes(error?.name)?error.name:'Error';throw error;}
}
function optionalNameUnavailable(error){
  if(error?.signedProfileStage==='properties_missing'&&error.httpStatus===200)return true;
  if(error?.signedProfileStage==='response')return error.httpStatus===403||error.httpStatus===429||Number.isInteger(error.httpStatus)&&error.httpStatus>=500&&error.httpStatus<=599;
  return ['request','reader'].includes(error?.signedProfileStage)&&['TypeError','AbortError','TimeoutError'].includes(error?.signedProfileError);
}
export class IdentityVerifier {
  constructor(store,{fetcher=globalThis.fetch.bind(globalThis),clock=Date.now}={}){this.store=store;this.fetcher=fetcher;this.clock=clock;this.keys=null;this.loading=null;}
  async trust(force=false){
    const now=this.clock();if(this.keys&&now<this.keys.notAfter&&now-this.keys.at<LIMITS.cacheMs&&(!force||now-this.keys.at<60000))return this.keys.values;
    const cached=this.store.meta('trust');let authorityAt=this.keys?.authorityAt??0;
    if(cached){try{
      let body=JSON.parse(cached.value);
      if(Array.isArray(body))body={v:2,publicKeys:body,source:'official',observedAt:cached.updated,notAfter:cached.updated+LIMITS.cacheMs,authorityAt:cached.updated};
      if(body?.v===2&&['official','mirror'].includes(body.source)&&Number.isSafeInteger(body.observedAt)&&Number.isSafeInteger(body.notAfter)&&Number.isSafeInteger(body.authorityAt)&&body.authorityAt>=0&&body.authorityAt<=now&&body.observedAt<=now&&body.notAfter>body.observedAt){
        authorityAt=Math.max(authorityAt,body.authorityAt);
        if(!this.keys&&now<body.notAfter&&now-cached.updated<LIMITS.cacheMs){this.keys={at:cached.updated,values:await this.importTrust(body.publicKeys),notAfter:body.notAfter,authorityAt};if(!force||now-cached.updated<60000)return this.keys.values;}
      }
    }catch{}}
    if(this.loading)return this.loading;
    this.loading=(async()=>{let stage='trust_fetch';try{
      let body;try{body=await boundedFetch(this.fetcher,PUBLIC_KEYS,65536);}catch(error){
        error.authStage='trust_fetch';if(!mayUseSnapshot(error))throw error;
        const snapshot=await loadSnapshot({fetcher:this.fetcher,clock:this.clock,minimumObservedAt:authorityAt,importKeys:values=>this.importTrust(values)});
        stage='trust_cache';const record={v:2,publicKeys:snapshot.publicKeys,source:'mirror',observedAt:snapshot.observedAt,notAfter:snapshot.notAfter,authorityAt};
        this.store.saveMeta('trust',record,now);this.keys={at:now,values:snapshot.values,notAfter:snapshot.notAfter,authorityAt};this.propertyKeys={at:now,values:snapshot.propertyValues,notAfter:snapshot.notAfter};return snapshot.values;
      }
      stage='trust_shape';if(!body||!Array.isArray(body.playerCertificateKeys)||!body.playerCertificateKeys.length||body.playerCertificateKeys.length>8)throw new Error('identity_unavailable');
      const values=body.playerCertificateKeys.map(key=>key?.publicKey);stage='trust_import';const imported=await this.importTrust(values);stage='trust_cache';
      this.store.saveMeta('trust',{v:2,publicKeys:values,source:'official',observedAt:now,notAfter:now+LIMITS.cacheMs,authorityAt:now},now);this.keys={at:now,values:imported,notAfter:now+LIMITS.cacheMs,authorityAt:now};
      if(Array.isArray(body.profilePropertyKeys)){try{this.propertyKeys={at:now,values:await this.importTrust(body.profilePropertyKeys.map(key=>key?.publicKey)),notAfter:now+LIMITS.cacheMs};}catch{this.propertyKeys=null;}}
      return imported;
    }catch(error){error.authStage=stage;throw error;}})();try{return await this.loading;}finally{this.loading=null;}
  }
  async profileTrust(){
    const now=this.clock();if(this.propertyKeys&&now<this.propertyKeys.notAfter&&now-this.propertyKeys.at<LIMITS.cacheMs)return this.propertyKeys.values;
    let body;try{body=await boundedFetch(this.fetcher,PUBLIC_KEYS,65536);}catch(error){
      error.authStage='trust_fetch';if(!mayUseSnapshot(error))throw error;
      const snapshot=await loadSnapshot({fetcher:this.fetcher,clock:this.clock,minimumObservedAt:this.keys?.authorityAt??0,importKeys:values=>this.importTrust(values)});
      this.propertyKeys={at:now,values:snapshot.propertyValues,notAfter:snapshot.notAfter};return snapshot.propertyValues;
    }
    if(!Array.isArray(body?.profilePropertyKeys))throw new Error('identity_unavailable');
    const values=await this.importTrust(body.profilePropertyKeys.map(key=>key?.publicKey));this.propertyKeys={at:now,values,notAfter:now+LIMITS.cacheMs};return values;
  }
  async importTrust(values){if(!Array.isArray(values)||values.length<1||values.length>8)throw new Error('auth');const keys=[];for(const value of values){const key=await crypto.subtle.importKey('spki',unbase64(value,2048),{name:'RSASSA-PKCS1-v1_5',hash:'SHA-1'},false,['verify']);if(key.algorithm.modulusLength<2048||key.algorithm.modulusLength>4096)throw new Error('auth');keys.push(key);}return keys;}
  async verify(data,challenge){
    let stage='decode';try{
    if(!UUID.test(data.uuid)||data.keyExpires<=this.clock()||challenge.expires<=this.clock())throw new Error('auth');
    const der=unbase64(data.key,2048),signature=unbase64(data.keySig,1024),proof=unbase64(data.sig,1024),signed=certificateBytes(data.uuid,data.keyExpires,der);
    stage='trust';let trust=await this.trust();stage='certificate';let verified=false;for(const key of trust)if(await crypto.subtle.verify('RSASSA-PKCS1-v1_5',key,signature,signed)){verified=true;break;}
    if(!verified){stage='trust';trust=await this.trust(true);stage='certificate';for(const key of trust)if(await crypto.subtle.verify('RSASSA-PKCS1-v1_5',key,signature,signed)){verified=true;break;}}
    if(!verified)throw new Error('auth');stage='proof';const key=await crypto.subtle.importKey('spki',der,{name:'RSASSA-PKCS1-v1_5',hash:'SHA-256'},false,['verify']);if(key.algorithm.modulusLength<2048||key.algorithm.modulusLength>4096||!await crypto.subtle.verify('RSASSA-PKCS1-v1_5',key,proof,proofBytes(challenge.nonce)))throw new Error('auth');
    stage='profile_cache';let profile=this.store.profile(data.uuid,this.clock());if(!profile){
      stage='profile_fetch';let body;try{body=await boundedFetch(this.fetcher,PROFILE+data.uuid.replaceAll('-',''),16384);}catch(error){
        if(!mayUseSnapshot({...error,authStage:'trust_fetch'}))throw error;
        stage='profile_trust';const keys=await this.profileTrust();stage='profile_signed_fetch';
        try{profile=await loadSignedProfile(data.uuid,{fetcher:this.fetcher,clock:this.clock,keys});}catch(error){
          if(!optionalNameUnavailable(error))throw error;
          // UUID certificate and nonce proof already authenticated this account.
          // This deterministic label is NOT a claimed Minecraft username. Retry
          // public name discovery after at most one minute, never twelve hours.
          profile={name:'p_'+data.uuid.replaceAll('-','').slice(0,14),notAfter:this.clock()+60000};
        }
      }
      if(body){stage='profile_validate';if(body.id!==data.uuid.replaceAll('-','')||typeof body.name!=='string'||!NAME.test(body.name))throw new Error('auth');profile={name:body.name};}
      if(!profile)throw new Error('auth');stage='profile_cache';this.store.saveProfile(data.uuid,profile.name,this.clock(),profile.notAfter);
    }
    stage='expiry';
    if(data.keyExpires<=this.clock()||challenge.expires<=this.clock())throw new Error('auth');return {uuid:data.uuid,name:profile.name,keyExpires:data.keyExpires};
    }catch(error){const failure=new Error('auth');failure.authStage=['trust_fetch','trust_shape','trust_import','trust_cache'].includes(error?.authStage)?error.authStage:stage;if(Number.isInteger(error?.httpStatus)&&error.httpStatus>=100&&error.httpStatus<=599)failure.httpStatus=error.httpStatus;if(['timeout','request','response','reader','decode','parse'].includes(error?.dependencyStage))failure.dependencyStage=error.dependencyStage;if(['TypeError','TimeoutError','AbortError','SyntaxError','RangeError','Error'].includes(error?.dependencyError))failure.dependencyError=error.dependencyError;if(['validate','request','response','reader','parse','property','property_shape','properties_missing','properties_ambiguous','value_encoding','signature_encoding','signature','payload','freshness','identity'].includes(error?.signedProfileStage))failure.signedProfileStage=error.signedProfileStage;if(['TypeError','TimeoutError','AbortError','SyntaxError','RangeError','Error'].includes(error?.signedProfileError))failure.signedProfileError=error.signedProfileError;throw failure;}
  }
}
