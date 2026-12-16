import test from 'node:test';
import assert from 'node:assert/strict';
import {RelayHub} from '../src/hub.mjs';
import {LIMITS,emptyLook} from '../src/protocol.mjs';
import {A,B,C,Socket,testHub,join,send,fakeIdentity,memory,realIdentity,authPacket} from './support.mjs';
const ROOM='1234567890abcdef1234567890abcdef',OTHER='fedcba0987654321fedcba0987654321';

test('full signed hub auth joins a real socket; no opt-in bypass or client name claim exists',async()=>{
  const f=memory(),{verifier}=await realIdentity(f),hub=new RelayHub(f.store,verifier,{clock:f.clock}),socket=new Socket();assert.equal(hub.canAccept(),'');hub.attach(socket);const challenge=socket.latest('challenge');await hub.receive(socket,JSON.stringify(await authPacket(A,challenge,f.clock()+3600000)));assert.deepEqual(socket.latest('ready'),{t:'ready',v:1,uuid:A,name:'Amber'});assert.equal(hub.sessions.size,1);assert.equal(socket.attachment.uuid,A);assert(!JSON.stringify(socket.attachment).includes('keySig'));
});
test('presence/chat/looks remain in the hashed room; no chat is stored in SQLite or hibernation attachments',async()=>{
  const f=testHub(),a=await join(f.hub,A),b=await join(f.hub,B),c=await join(f.hub,C);await send(f.hub,a,{t:'room',room:ROOM});await send(f.hub,b,{t:'room',room:ROOM});await send(f.hub,c,{t:'room',room:OTHER});await send(f.hub,b,{t:'look',look:{...emptyLook(),pet:'pocket_fox'}});assert.equal(a.latest('presence').people.length,2);assert.equal(a.latest('presence').people.find(p=>p.uuid===B).look.pet,'pocket_fox');assert.equal(c.latest('presence').people.length,1);
  const text='We found a stronghold';await send(f.hub,a,{t:'chat',text});assert.equal(a.latest('chat').name,'Amber');assert.equal(b.latest('chat').text,text);assert.equal(c.latest('chat'),undefined);assert.equal(a.latest('chat').room,ROOM);assert(!f.sql.content().includes(text));assert(!f.sql.content().includes(ROOM));assert(!JSON.stringify(a.attachment).includes(text));assert(!JSON.stringify(b.attachment).includes(text));
  await send(f.hub,a,{t:'chat',text:'n1gg3r'});assert.equal(a.latest('error').code,'filtered');assert.equal(b.sent.filter(m=>m.t==='chat').length,1);await send(f.hub,b,{t:'room',room:''});assert.equal(a.latest('presence').people.length,1);assert.deepEqual(b.latest('presence'),{t:'presence',room:'',people:[]});
});
test('duplicate identities replace old sessions, malformed identity claims close rather than mutate scores',async()=>{
  const f=testHub(),a=await join(f.hub,A);await send(f.hub,a,{t:'room',room:ROOM});const replacement=await join(f.hub,A);assert.equal(a.closed.code,4004);assert.equal(f.hub.sessions.size,1);assert.equal(replacement.latest('ready').uuid,A);await send(f.hub,replacement,{t:'score',uuid:B,tier:40,log:1,flight:1});assert.equal(replacement.closed.code,4000);assert.deepEqual(f.store.boards().industry,[]);
});
test('hibernation restores room, catalog look and per-account budgets without resurrecting closed sockets',async()=>{
  const f=testHub(),a=await join(f.hub,A),b=await join(f.hub,B);await send(f.hub,a,{t:'room',room:ROOM});await send(f.hub,b,{t:'room',room:ROOM});await send(f.hub,a,{t:'look',look:{...emptyLook(),hat:'fern_cap'}});for(const text of ['one','two','three'])await send(f.hub,a,{t:'chat',text});
  const resumed=new RelayHub(f.store,fakeIdentity(f.clock),{clock:f.clock,sockets:[a,b]});assert.equal(resumed.presence(ROOM).people[0].look.hat,'fern_cap');await send(resumed,a,{t:'chat',text:'four'});assert.equal(a.latest('error').code,'rate');f.advance(30000);await send(resumed,b,{t:'ping'});assert.equal(b.latest('pong').t,'pong');resumed.disconnected(a);const again=new RelayHub(f.store,fakeIdentity(f.clock),{clock:f.clock,sockets:[a,b]});assert.equal(again.sessions.size,1);assert.equal(again.presence(ROOM).people[0].uuid,B);
});
test('per-UUID score/query/chat budgets survive reconnect; category rules bound writes and flood closes',async()=>{
  const f=testHub(),a=await join(f.hub,A);await send(f.hub,a,{t:'score',tier:0,log:9,flight:5});f.hub.disconnected(a);const b=await join(f.hub,A);await send(f.hub,b,{t:'score',tier:40,log:9,flight:999});assert.equal(b.latest('error').code,'rate');assert.equal(f.store.boards().industry[0].tier,0);f.advance(30001);await send(f.hub,b,{t:'score',tier:8,log:1,flight:10});assert.equal(f.store.boards().industry[0].tier,8);await send(f.hub,b,{t:'boards'});assert.equal(b.latest('boards').industry[0].tier,8);await send(f.hub,b,{t:'boards'});assert.equal(b.latest('error').code,'rate');for(let i=0;i<5&&!b.closed;i++)await send(f.hub,b,{t:'boards'});assert.equal(b.closed.code,4009);
});
test('auth timeout, key/session expiry and ninety-second heartbeat timeout remove presence',async()=>{
  const f=testHub(),waiting=new Socket();f.hub.attach(waiting);f.advance(60001);f.hub.sweep();assert.equal(waiting.closed.code,4001);const a=await join(f.hub,A),b=await join(f.hub,B);await send(f.hub,a,{t:'room',room:ROOM});await send(f.hub,b,{t:'room',room:ROOM});f.advance(60000);await send(f.hub,b,{t:'ping'});f.advance(30001);f.hub.sweep();assert.equal(a.closed.code,4003);assert.equal(b.latest('presence').people.length,1);const state=f.hub.sessions.get(b);state.keyExpires=f.clock()+10;f.hub.save(b,state);f.advance(11);f.hub.sweep();assert.equal(b.closed.code,4002);assert.equal(f.hub.nextDeadline(),Infinity);
});
test('socket, unauthenticated and room capacity stay bounded after fake-DO hibernation',async()=>{
  let f=testHub();for(let i=0;i<LIMITS.unauth;i++)f.hub.attach(new Socket());assert.equal(f.hub.canAccept(),'capacity');f.advance(60001);assert.equal(f.hub.canAccept(),'');
  const fixtures=[];for(let i=0;i<LIMITS.sockets;i++){const socket=new Socket();f.hub.attach(socket);const s=f.hub.sessions.get(socket);s.uuid=`00000000-0000-4000-8000-${String(i).padStart(12,'0')}`;s.name='Player';s.keyExpires=s.until=f.clock()+3600000;s.room=i<128?ROOM:OTHER;f.hub.save(socket,s);fixtures.push(socket);}const resumed=new RelayHub(f.store,fakeIdentity(f.clock),{clock:f.clock,sockets:fixtures});assert.equal(resumed.canAccept(),'capacity');assert.equal(resumed.presence(ROOM).people.length,128);const extra=fixtures[128];await send(resumed,extra,{t:'room',room:ROOM});assert.equal(extra.latest('error').code,'capacity');assert.equal(resumed.sessions.get(extra).room,OTHER);assert(new TextEncoder().encode(JSON.stringify(resumed.presence(ROOM))).length<=LIMITS.outbound);
});
