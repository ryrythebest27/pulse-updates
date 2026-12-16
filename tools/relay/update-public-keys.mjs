import {createHash} from 'node:crypto';
import {writeFile,rename,unlink} from 'node:fs/promises';
import {pathToFileURL} from 'node:url';
import {parseJSON} from '../../relay/src/protocol.mjs';
import {SNAPSHOT_SOURCE,SNAPSHOT_MAX_AGE_MS,validateSnapshot} from '../../relay/src/trust-snapshot.mjs';

const MAX_REGISTRY_BYTES=65536;
const target=new URL('../../relay/mojang-player-keys.json',import.meta.url);
const digest=bytes=>createHash('sha256').update(bytes).digest('hex');
const importKeys=values=>Promise.all(values.map(value=>crypto.subtle.importKey('spki',Buffer.from(value,'base64'),{name:'RSASSA-PKCS1-v1_5',hash:'SHA-1'},false,['verify'])));

/** Pure build step so tests never need network or a file write. */
export async function buildSnapshot(raw,observedAt){
  if(!(raw instanceof Uint8Array)||raw.byteLength>MAX_REGISTRY_BYTES)throw new Error('Public registry size bound');
  const body=parseJSON(new TextDecoder('utf-8',{fatal:true}).decode(raw),MAX_REGISTRY_BYTES,2048);
  const category=rows=>{if(!Array.isArray(rows)||rows.length<1||rows.length>8)throw new Error('Public issuer list bound');return rows.map(row=>{
    if(!row||typeof row!=='object'||Array.isArray(row)||Object.keys(row).length!==1||typeof row.publicKey!=='string')throw new Error('Invalid public issuer entry');
    return {publicKey:row.publicKey,sha256:digest(Buffer.from(row.publicKey,'base64'))};
  });};
  if(!body||typeof body!=='object')throw new Error('Public registry shape');
  const snapshot={schema:2,source:SNAPSHOT_SOURCE,observedAt,notAfter:observedAt+SNAPSHOT_MAX_AGE_MS,registrySha256:digest(raw),playerCertificateKeys:category(body.playerCertificateKeys),profilePropertyKeys:category(body.profilePropertyKeys)};
  await validateSnapshot(snapshot,{now:observedAt,importKeys});return snapshot;
}

async function main(){
  if(process.argv.length!==2)throw new Error('This updater accepts no URL or output arguments');
  const response=await fetch(SNAPSHOT_SOURCE,{method:'GET',redirect:'manual',headers:{accept:'application/json'},signal:AbortSignal.timeout(10000)});
  if(response.status!==200||!response.body||Number(response.headers.get('content-length')??0)>MAX_REGISTRY_BYTES)throw new Error('Official public registry unavailable: HTTP '+response.status);
  const reader=response.body.getReader(),parts=[];let size=0;
  try{for(;;){const {done,value}=await reader.read();if(done)break;size+=value.byteLength;if(size>MAX_REGISTRY_BYTES)throw new Error('Public registry size bound');parts.push(value);}}finally{await reader.cancel().catch(()=>{});}
  const raw=new Uint8Array(size);let at=0;for(const part of parts){raw.set(part,at);at+=part.length;}
  const snapshot=await buildSnapshot(raw,Date.now());
  const temporary=new URL(target.href+'.'+process.pid+'.tmp');
  try{await writeFile(temporary,JSON.stringify(snapshot,null,2)+'\n',{encoding:'utf8',flag:'wx'});await rename(temporary,target);}finally{await unlink(temporary).catch(error=>{if(error.code!=='ENOENT')throw error;});}
  console.log('Updated public Mojang issuer snapshot: '+snapshot.playerCertificateKeys.length+' certificate keys, '+snapshot.profilePropertyKeys.length+' profile-property keys; observed '+new Date(snapshot.observedAt).toISOString()+'; expires '+new Date(snapshot.notAfter).toISOString());
}
if(process.argv[1]&&pathToFileURL(process.argv[1]).href===import.meta.url)await main();
