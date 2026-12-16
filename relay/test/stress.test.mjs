import test from 'node:test';
import assert from 'node:assert/strict';
import {readFile} from 'node:fs/promises';
import {RelayHub} from '../src/hub.mjs';
import {CATALOG,LIMITS,emptyLook} from '../src/protocol.mjs';
import {testHub,join,send,fakeIdentity,memory} from './support.mjs';

test('static relay cosmetic IDs exactly match the client catalog slots',async()=>{
  const source=await readFile(new URL('../../src/main/java/ultrafps/pulse/cosmetics/CosmeticCatalog.java',import.meta.url),'utf8');
  const expected={hat:[],glasses:[],cape:[],pet:[]};for(const match of source.matchAll(/new Item\("([a-z_]+)",[^\n]+?Slot\.(HAT|GLASSES|CAPE|PET),/g))expected[match[2].toLowerCase()].push(match[1]);for(const slot of Object.keys(expected))assert.deepEqual(CATALOG[slot].slice(1),expected[slot]);
});
test('SQLite account caches and persistent leaderboard storage remain bounded',()=>{
  const f=memory();for(let i=0;i<LIMITS.accounts;i++){const uuid=`00000000-0000-4000-8000-${String(i).padStart(12,'0')}`;assert(f.store.score(uuid,'Player',i%10,i,i,f.clock()));f.store.saveProfile(uuid,'Player',f.clock()+i);}
  const extra='ffffffff-ffff-4fff-8fff-ffffffffffff';assert.equal(f.store.score(extra,'Extra',40,1,1,f.clock()),false);f.store.saveProfile(extra,'Extra',f.clock()+5000);assert.equal(f.store.rows('SELECT COUNT(*) AS n FROM relay_profiles')[0].n,LIMITS.accounts);assert.equal(f.store.rows('SELECT COUNT(*) AS n FROM relay_scores')[0].n,LIMITS.accounts);assert.equal(f.store.boards().industry.length,LIMITS.board);
});
test('64-account ten-minute room/chat/score simulation survives recurring hibernation and identity replacement',async()=>{
  const f=testHub(),peers=[];let hub=f.hub,chatFrames=0,hibernations=0;const rooms=Array.from({length:4},(_,i)=>String(i+1).repeat(32));
  for(let second=0;second<600;second++){
    f.advance(1000);
    if(peers.length<64&&hub.canAccept()===''){const i=peers.length,uuid=`00000000-0000-4000-8000-${String(i).padStart(12,'0')}`,socket=await join(hub,uuid);await send(hub,socket,{t:'room',room:rooms[i%4]});peers.push({socket,uuid});}
    for(let i=0;i<peers.length;i++){
      const peer=peers[i];if(second%30===i%30)await send(hub,peer.socket,{t:'ping'});
      if(second%60===i%60){await send(hub,peer.socket,{t:'score',tier:i%10,log:second+i,flight:second+i});if(i%8===0)await send(hub,peer.socket,{t:'boards'});}
      if(second%60===(i+15)%60){const room=hub.sessions.get(peer.socket).room;const before=peers.map(other=>other.socket.sent.length);await send(hub,peer.socket,{t:'chat',text:'Wave '+second+' looks promising'});for(let n=0;n<peers.length;n++)for(const message of peers[n].socket.sent.slice(before[n]))if(message.t==='chat'){assert.equal(hub.sessions.get(peers[n].socket).room,room);assert.equal(message.room,room);chatFrames++;}}
    }
    if(second>0&&second%120===0){const peer=peers[(second/120)%peers.length],old=peer.socket;peer.socket=await join(hub,peer.uuid);assert.equal(old.closed.code,4004);await send(hub,peer.socket,{t:'room',room:rooms[0]});}
    if(second%17===0){hub=new RelayHub(f.store,fakeIdentity(f.clock),{clock:f.clock,sockets:peers.map(peer=>peer.socket)});hibernations++;}
    hub.sweep();assert.equal(hub.sessions.size,peers.length);for(const room of rooms)assert(hub.presence(room).people.length<=LIMITS.room);
  }
  assert.equal(peers.length,64);assert(chatFrames>5000);assert(hibernations>30);assert.equal(f.store.rows('SELECT COUNT(*) AS n FROM relay_scores')[0].n,64);assert.equal(f.store.boards().industry[0].tier,9);assert(!f.sql.content().includes('looks promising'));assert(!f.sql.content().includes(rooms[0]));console.log(`RELAY_SIM accounts=64 seconds=600 hibernations=${hibernations} scopedChatDeliveries=${chatFrames} scoreRows=64`);
});
