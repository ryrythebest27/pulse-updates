import {RelayStore} from './store.mjs';
import {IdentityVerifier} from './identity.mjs';
import {RelayHub} from './hub.mjs';

/** One intentionally bounded hobby-client hub; room hashes never create arbitrary Durable Objects. */
export class PulseRelay {
  constructor(ctx,env){
    this.ctx=ctx;this.env=env;this.store=new RelayStore(ctx.storage.sql);this.hub=new RelayHub(this.store,new IdentityVerifier(this.store),{sockets:ctx.getWebSockets()});this.alarmAt=0;
    ctx.blockConcurrencyWhile(async()=>{this.alarmAt=await ctx.storage.getAlarm()??0;this.hub.sweep();await this.schedule();});
  }
  async schedule(){const deadline=this.hub.nextDeadline();if(!Number.isFinite(deadline)){if(this.alarmAt){await this.ctx.storage.deleteAlarm();this.alarmAt=0;}return;}const next=Math.max(Date.now()+1000,Math.min(deadline,Date.now()+30000));if(!this.alarmAt||this.alarmAt>next){await this.ctx.storage.setAlarm(next);this.alarmAt=next;}}
  async fetch(request){
    if(request.method!=='GET'||request.headers.get('Upgrade')?.toLowerCase()!=='websocket')return new Response('WebSocket upgrade required',{status:426,headers:{'cache-control':'no-store'}});
    const denied=this.hub.canAccept();if(denied)return new Response('Relay '+denied,{status:429,headers:{'retry-after':'30','cache-control':'no-store'}});
    const [client,server]=Object.values(new WebSocketPair());this.ctx.acceptWebSocket(server);this.hub.attach(server);await this.schedule();return new Response(null,{status:101,webSocket:client});
  }
  async webSocketMessage(socket,message){await this.hub.receive(socket,message);await this.schedule();}
  async webSocketClose(socket){this.hub.disconnected(socket);await this.schedule();}
  async webSocketError(socket){this.hub.disconnected(socket);await this.schedule();}
  async alarm(){this.alarmAt=0;this.hub.sweep();await this.schedule();}
}
export default {
  async fetch(request,env){
    const url=new URL(request.url);if(url.pathname==='/v1/health'&&request.method==='GET')return Response.json({service:'Pulse relay',v:1},{headers:{'cache-control':'no-store'}});
    if(url.pathname!=='/v1/ws'||url.search)return new Response('Not found',{status:404});
    if(request.method!=='GET')return new Response('Method not allowed',{status:405});
    if(request.headers.get('Upgrade')?.toLowerCase()!=='websocket')return new Response('WebSocket upgrade required',{status:426});
    return env.PULSE_RELAY.get(env.PULSE_RELAY.idFromName('pulse-relay-v1')).fetch(request);
  }
};
