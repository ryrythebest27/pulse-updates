import {DatabaseSync} from 'node:sqlite';
import {RelayStore} from '../src/store.mjs';
import {RelayHub} from '../src/hub.mjs';
import {IdentityVerifier,certificateBytes,proofBytes,base64,PUBLIC_KEYS,PROFILE} from '../src/identity.mjs';

export const A='11111111-1111-4111-8111-111111111111',B='22222222-2222-4222-8222-222222222222',C='33333333-3333-4333-8333-333333333333';
export class SqliteAPI {
  constructor(){this.db=new DatabaseSync(':memory:');this.statements=[];}
  exec(sql,...values){this.statements.push({sql,values:structuredClone(values)});const statement=this.db.prepare(sql);const rows=statement.columns().length?statement.all(...values):(statement.run(...values),[]);return {toArray:()=>rows,[Symbol.iterator]:()=>rows[Symbol.iterator]()};}
  content(){return ['relay_profiles','relay_scores','relay_rates','relay_meta'].map(table=>JSON.stringify(this.db.prepare('SELECT * FROM '+table).all())).join('\n');}
}
export class Socket {
  constructor(){this.sent=[];this.attachment=null;this.closed=null;}
  send(text){if(this.closed)throw new Error('closed');this.sent.push(JSON.parse(text));}
  close(code,reason){this.closed={code,reason};}
  serializeAttachment(value){this.attachment=structuredClone(value);}
  deserializeAttachment(){return structuredClone(this.attachment);}
  latest(type){return this.sent.findLast(message=>message.t===type);}
}
export function memory(){let now=1800000000000;const clock=()=>now;const sql=new SqliteAPI(),store=new RelayStore(sql);return {sql,store,clock,advance:ms=>now+=ms};}
export function fakeIdentity(clock){return {async verify(data){return {uuid:data.uuid,name:data.uuid===A?'Amber':data.uuid===B?'Birch':'Cedar',keyExpires:clock()+3600000};}};}
export function testHub(){const fixture=memory();return {...fixture,hub:new RelayHub(fixture.store,fakeIdentity(fixture.clock),{clock:fixture.clock})};}
export async function join(hub,uuid=A){const socket=new Socket();hub.attach(socket);await hub.receive(socket,JSON.stringify({t:'auth',v:1,uuid,key:'AA==',keySig:'AA==',keyExpires:4102440000000,sig:'AA=='}));return socket;}
export const send=(hub,socket,body)=>hub.receive(socket,JSON.stringify(body));

let keys;
export async function signingKeys(){if(!keys)keys=(async()=>{
  const root=await crypto.subtle.generateKey({name:'RSASSA-PKCS1-v1_5',modulusLength:4096,publicExponent:new Uint8Array([1,0,1]),hash:'SHA-1'},true,['sign','verify']);
  const player=await crypto.subtle.generateKey({name:'RSASSA-PKCS1-v1_5',modulusLength:2048,publicExponent:new Uint8Array([1,0,1]),hash:'SHA-256'},true,['sign','verify']);
  return {root,player,rootDer:new Uint8Array(await crypto.subtle.exportKey('spki',root.publicKey)),playerDer:new Uint8Array(await crypto.subtle.exportKey('spki',player.publicKey))};
})();return keys;}
export async function authPacket(uuid,challenge,expires,overrides={}){const {root,player,playerDer}=await signingKeys();const keySig=new Uint8Array(await crypto.subtle.sign('RSASSA-PKCS1-v1_5',root.privateKey,certificateBytes(uuid,expires,playerDer)));const sig=new Uint8Array(await crypto.subtle.sign('RSASSA-PKCS1-v1_5',player.privateKey,proofBytes(challenge.nonce)));return {t:'auth',v:1,uuid,key:base64(playerDer),keySig:base64(keySig),keyExpires:expires,sig:base64(sig),...overrides};}
export async function realIdentity(fixture,custom){const {rootDer}=await signingKeys();const calls=[];const fetcher=async(url,options)=>{calls.push({url,options});if(custom){const result=await custom(url,options);if(result)return result;}if(url===PUBLIC_KEYS)return Response.json({playerCertificateKeys:[{publicKey:base64(rootDer)}],profilePropertyKeys:[{publicKey:'not-a-trusted-player-key'}]});if(url.startsWith(PROFILE)){const compact=url.slice(PROFILE.length);return Response.json({id:compact,name:compact===A.replaceAll('-','')?'Amber':'Birch',properties:[{name:'textures',value:'ignored'}]});}throw new Error('Unexpected outbound destination');};return {calls,verifier:new IdentityVerifier(fixture.store,{fetcher,clock:fixture.clock})};}
