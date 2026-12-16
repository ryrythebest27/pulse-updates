import test from 'node:test';
import assert from 'node:assert/strict';
import {parseJSON,message,look,LIMITS,emptyLook} from '../src/protocol.mjs';
import {filterChat} from '../src/filter.mjs';
import {certificateBytes,unbase64,base64} from '../src/identity.mjs';
import {A,memory} from './support.mjs';

test('bounded JSON preserves legitimate numbers and rejects ambiguous hostile frames',()=>{
  assert.deepEqual({...parseJSON('{"n":-1.5e2,"a":[true,null,"ok"]}')},{n:-150,a:[true,null,'ok']});
  for(const raw of ['{"t":"ping","t":"score"}','{"__proto__":{}}','{"constructor":{}}','{"n":1e10000}','{"n":NaN}','[1,]','{"x":"\\ud800"}','{"x":"\\udc00"}','[1] trailing','{"n":01}','[[[[[[[[0]]]]]]]]','{"x":"'+('a'.repeat(LIMITS.inbound))+'"}'])assert.throws(()=>parseJSON(raw));
  assert.equal(parseJSON('{"emoji":"😀"}').emoji,'😀');assert.throws(()=>parseJSON('["'+('😀'.repeat(3000))+'"]'));
  assert.throws(()=>message('{"t":"chat","text":"hello","uuid":"'+A+'"}'));assert.throws(()=>message('{"t":"score","tier":1.1,"log":0,"flight":0}'));assert.throws(()=>message('{"t":"score","tier":1,"log":1e999,"flight":0}'));assert.throws(()=>message('{"t":"room","room":"mc.example.com"}'));
  assert.deepEqual(message('{"t":"look","look":{"hat":"fern_cap","glasses":"","cape":"","pet":""}}').look,{...emptyLook(),hat:'fern_cap'});assert.throws(()=>look({hat:'../anything',glasses:'',cape:'',pet:''}));assert.throws(()=>look({hat:'pocket_fox',glasses:'',cape:'',pet:''}));
});
test('chat moderation catches obvious evasion and leaves ordinary game conversation readable',()=>{
  for(const text of ['n1gg3r','n i g g e r','nіgger','niggers','ＰＯＲＮ','s3x','f*u*c*k','kill you','KILL U','k i l l y o u','iwillkillyou','kys','https://evil.example','join discord.gg/test','aaaaaaaa','buy buy buy buy','hello\u202Eworld','§cspoof'])assert.equal(filterChat(text),null,text);
  for(const text of ['Good game!','I will kill the boss next wave.','My assassin deck is ready.','Meet at the copper generator.','Hello 😀','A neat cocktail of cards'])assert.equal(filterChat(text),text,text);
  assert.equal(filterChat('  Good   game  '),'Good game');assert.equal(filterChat(' '.repeat(12)),null);
});
test('Mojang certificate bytes are UUID16 + signed big-endian expiry8 + DER',()=>{
  const der=new Uint8Array([48,1,255]),expires=1800000012345,bytes=certificateBytes(A,expires,der);assert.equal(bytes.length,27);assert.equal(bytes[0],0x11);assert.equal(bytes[6],0x41);assert.equal(new DataView(bytes.buffer).getBigInt64(16,false),BigInt(expires));assert.deepEqual(bytes.slice(24),der);
  for(const value of ['AA','AA=','A===','AA==\n','____','AB=='])assert.throws(()=>unbase64(value,1024));assert.equal(base64(unbase64('AA==',1)),'AA==');assert.throws(()=>unbase64('AAAA',1));
});
test('SQLite boards rank material tier before quantity and keep best reports without trusting a wallet',()=>{
  const {store,sql,clock}=memory();assert.equal(store.score(A,'Amber',0,1000000000,10,clock()),true);const b='22222222-2222-4222-8222-222222222222';store.score(b,'Birch',8,Math.log10(5),3,clock());let board=store.boards();assert.equal(board.industry[0].uuid,b);assert.equal(board.flight[0].uuid,A);
  store.score(b,'Birch',0,1e12,1,clock());board=store.boards();assert.equal(board.industry[0].tier,8);assert.equal(board.flight.find(row=>row.uuid===b).score,3);assert(!sql.content().includes('wallet'));
  for(let i=0;i<60;i++)store.score(`00000000-0000-4000-8000-${String(i).padStart(12,'0')}`,'Player',1,i,i,clock());assert.equal(store.boards().industry.length,50);assert.equal(store.boards().flight.length,50);
});
