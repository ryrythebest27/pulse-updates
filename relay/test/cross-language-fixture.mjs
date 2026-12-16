/** Optional Java interoperability fixture. Generates only disposable keys; never used by production. */
import {mkdir,writeFile,readFile} from 'node:fs/promises';
import {resolve,join} from 'node:path';
import assert from 'node:assert/strict';
import {A,authPacket,signingKeys,memory} from './support.mjs';
import {IdentityVerifier,base64,nonce,PUBLIC_KEYS,PROFILE} from '../src/identity.mjs';
import {message} from '../src/protocol.mjs';
const [operation,directory]=process.argv.slice(2),dir=resolve(directory??'');
if(operation==='prepare'){
  await mkdir(dir,{recursive:true});const now=Date.now(),challenge={nonce:nonce(),expires:now+60000},keyExpires=now+3600000,{rootDer,player,playerDer}=await signingKeys(),auth=await authPacket(A,challenge,keyExpires);
  await writeFile(join(dir,'input.json'),JSON.stringify({uuid:A,privatePkcs8:base64(new Uint8Array(await crypto.subtle.exportKey('pkcs8',player.privateKey))),publicDer:base64(playerDer),keySig:auth.keySig,keyExpires,nonce:challenge.nonce,now}),{flag:'wx'});
  await writeFile(join(dir,'trust.json'),JSON.stringify({uuid:A,rootDer:base64(rootDer),now,challenge}),{flag:'wx'});console.log('Disposable proof fixture prepared; no private key printed.');
}else if(operation==='verify'){
  const fixture=JSON.parse(await readFile(join(dir,'trust.json'),'utf8')),auth=message(await readFile(join(dir,'auth.json'),'utf8')),f=memory();const verifier=new IdentityVerifier(f.store,{clock:()=>fixture.now,fetcher:async url=>{if(url===PUBLIC_KEYS)return Response.json({playerCertificateKeys:[{publicKey:fixture.rootDer}]});if(url===PROFILE+fixture.uuid.replaceAll('-',''))return Response.json({id:fixture.uuid.replaceAll('-',''),name:'FixturePlayer'});throw new Error('Unexpected destination');}});const identity=await verifier.verify(auth,fixture.challenge);assert.equal(identity.uuid,fixture.uuid);assert.equal(identity.name,'FixturePlayer');await assert.rejects(verifier.verify(auth,{...fixture.challenge,nonce:nonce()}));console.log('JAVA_TO_NODE_MOJANG_PROOF PASS: actual Java signature accepted; changed challenge rejected.');
}else throw new Error('Use prepare|verify <disposable fixture directory>');
