import test from 'node:test';
import assert from 'node:assert/strict';
import worker,{PulseRelay} from '../src/worker.mjs';
import {A,SqliteAPI,Socket,memory,realIdentity,authPacket} from './support.mjs';

class Context {
  constructor(){this.sockets=[];this.alarm=null;this.sql=new SqliteAPI();this.storage={sql:this.sql,getAlarm:async()=>this.alarm,setAlarm:async value=>{this.alarm=value;},deleteAlarm:async()=>{this.alarm=null;}};}
  blockConcurrencyWhile(callback){this.initialized=Promise.resolve().then(callback);return this.initialized;}
  getWebSockets(){return this.sockets.filter(socket=>!socket.closed);}
  acceptWebSocket(socket){this.sockets.push(socket);}
  async fireAlarm(durable){this.alarm=null;await durable.alarm();}
}
test('worker exposes only fixed websocket/health routes, a single fixed DO and no URL auth shortcuts',async()=>{
  let name='',passed=false;const env={PULSE_RELAY:{idFromName(value){name=value;return 'only-object';},get(id){assert.equal(id,'only-object');return {fetch:async()=>{passed=true;return new Response('routed');}};}}};
  assert.equal((await worker.fetch(new Request('https://relay.test/v1/health'),env)).status,200);
  for(const url of ['/','/v1/ws?token=abc','/v1/ws/anything','/auth?test=true'])assert.equal((await worker.fetch(new Request('https://relay.test'+url),env)).status,404);
  assert.equal((await worker.fetch(new Request('https://relay.test/v1/ws'),env)).status,426);assert.equal((await worker.fetch(new Request('https://relay.test/v1/ws',{method:'POST'}),env)).status,405);
  assert.equal((await worker.fetch(new Request('https://relay.test/v1/ws',{headers:{Upgrade:'websocket'}}),env)).status,200);assert(passed);assert.equal(name,'pulse-relay-v1');
});
test('native fake-DO adapter uses hibernating acceptance and exact attachment/SQL resume; alarms do not postpone deadlines',async()=>{
  const originalResponse=globalThis.Response,originalPair=globalThis.WebSocketPair,originalFetch=globalThis.fetch,originalNow=Date.now;let now=1800000000000;
  try{
    Date.now=()=>now;
    // Runtime-only shims live in tests. Production has no fixture URL, environment key or auth bypass.
    globalThis.Response=class extends originalResponse{constructor(body,init){if(init?.status===101)return {status:101,webSocket:init.webSocket};super(body,init);}};
    globalThis.WebSocketPair=class {constructor(){const client=new Socket(),server=new Socket();client.partner=server;server.partner=client;this[0]=client;this[1]=server;}};
    const identity=await realIdentity({...memory(),clock:()=>now});globalThis.fetch=identity.verifier.fetcher;
    const ctx=new Context();let durable=new PulseRelay(ctx,{});await ctx.initialized;assert.equal(ctx.alarm,null);const response=await durable.fetch(new Request('https://relay.test/v1/ws',{headers:{Upgrade:'websocket'}}));assert.equal(response.status,101);const socket=response.webSocket.partner;assert.equal(ctx.sockets.length,1);assert.equal(ctx.alarm,now+30000);const challenge=socket.latest('challenge');
    await durable.webSocketMessage(socket,JSON.stringify(await authPacket(A,challenge,now+3600000)));assert.equal(socket.latest('ready').name,'Amber');const room='1234567890abcdef1234567890abcdef';await durable.webSocketMessage(socket,JSON.stringify({t:'room',room}));await durable.webSocketMessage(socket,JSON.stringify({t:'score',tier:8,log:1,flight:50}));assert.equal(durable.store.boards().industry[0].tier,8);
    now+=10000;await durable.webSocketMessage(socket,'{"t":"ping"}');assert.equal(ctx.alarm,1800000030000);durable=new PulseRelay(ctx,{});await ctx.initialized;assert.equal(durable.hub.presence(room).people[0].uuid,A);assert.equal(durable.store.boards().flight[0].score,50);assert.equal(socket.latest('pong').t,'pong');
    now=1800000030000;await ctx.fireAlarm(durable);assert.equal(ctx.alarm,now+30000);now=1800000100001;await ctx.fireAlarm(durable);assert.equal(socket.closed.code,4003);assert.equal(ctx.alarm,null);assert.equal(durable.hub.sessions.size,0);
  }finally{globalThis.Response=originalResponse;globalThis.WebSocketPair=originalPair;globalThis.fetch=originalFetch;Date.now=originalNow;}
});
