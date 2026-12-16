import {LIMITS,message,emptyLook,look,UUID,NAME,ROOM} from './protocol.mjs';
import {filterChat} from './filter.mjs';
import {nonce} from './identity.mjs';

const RULES=Object.freeze({all:[30,10000],ping:[2,5000],room:[2,2000],look:[2,2000],chat:[3,10000],chatMinute:[12,60000],score:[1,30000],boards:[1,10000],auth:[3,60000],connect:[32,60000]});
function take(budgets,key,now){const [cap,ms]=RULES[key];let entry=budgets[key];if(!entry||!Number.isFinite(entry.n)||!Number.isFinite(entry.at))entry={n:cap,at:now};entry.n=Math.min(cap,Math.max(0,entry.n)+Math.max(0,now-entry.at)*cap/ms);entry.at=now;const okay=entry.n>=1;if(okay)entry.n--;budgets[key]=entry;return okay;}

/** No timer intervals, raw chat history, raw server addresses or user-provided fetch destinations. */
export class RelayHub {
  constructor(store,verifier,{clock=Date.now,sockets=[]}={}){
    this.store=store;this.verifier=verifier;this.clock=clock;this.sessions=new Map();
    for(const socket of sockets){try{const s=socket.deserializeAttachment();if(!s||s.v!==1||s.closed||s.authenticating||!Number.isSafeInteger(s.at)||!Number.isSafeInteger(s.expires)||typeof s.nonce!=='string'||!/^[A-Za-z0-9_-]{43}$/.test(s.nonce)||typeof s.uuid!=='string'||s.uuid!==''&&!UUID.test(s.uuid)||typeof s.name!=='string'||s.uuid&&!NAME.test(s.name)||typeof s.room!=='string'||s.room!==''&&!ROOM.test(s.room)||!s.rates||typeof s.rates!=='object')throw new Error();s.look=look(s.look);this.sessions.set(socket,s);}catch{try{socket.close(4000,'Session could not resume');}catch{}}}
  }
  save(socket,s){socket.serializeAttachment(s);}
  canAccept(){this.sweep();if(this.sessions.size>=LIMITS.sockets||[...this.sessions.values()].filter(s=>!s.uuid).length>=LIMITS.unauth)return 'capacity';let gate={};const old=this.store.meta('connect');if(old){try{gate=JSON.parse(old.value);}catch{}}const okay=take(gate,'connect',this.clock());this.store.saveMeta('connect',gate,this.clock());return okay?'':'rate';}
  attach(socket){const now=this.clock(),s={v:1,nonce:nonce(),expires:now+LIMITS.authMs,created:now,at:now,uuid:'',name:'',keyExpires:0,until:0,room:'',look:emptyLook(),rates:{},strikes:0,strikeAt:now,authenticating:false,closed:false};this.sessions.set(socket,s);this.save(socket,s);this.send(socket,{t:'challenge',v:1,nonce:s.nonce,expires:s.expires});}
  send(socket,body){try{const text=JSON.stringify(body);if(new TextEncoder().encode(text).length>LIMITS.outbound)throw new Error();socket.send(text);return true;}catch{return false;}}
  remove(socket,code=1000,reason='Disconnected',broadcast=true){const s=this.sessions.get(socket);if(!s)return;this.sessions.delete(socket);s.closed=true;try{this.save(socket,s);}catch{}if(s.uuid)this.store.saveRates(s.uuid,s.rates,this.clock());try{socket.close(code,reason);}catch{}if(broadcast&&s.room)this.broadcast(s.room);}
  disconnected(socket){this.remove(socket,1000,'Disconnected');}
  error(socket,code){this.send(socket,{t:'error',code});}
  presence(room){return {t:'presence',room,people:room?[...this.sessions.values()].filter(s=>s.uuid&&s.room===room).slice(0,LIMITS.room).sort((a,b)=>a.uuid.localeCompare(b.uuid)).map(s=>({uuid:s.uuid,name:s.name,look:{...s.look}})):[]};}
  broadcast(room){if(!room)return;let failed=false;const body=this.presence(room);for(const [socket,s] of [...this.sessions])if(s.uuid&&s.room===room&&!this.send(socket,body)){this.remove(socket,1001,'Connection unavailable',false);failed=true;}if(failed){const fresh=this.presence(room);for(const [socket,s] of this.sessions)if(s.uuid&&s.room===room)this.send(socket,fresh);}}
  sweep(){const now=this.clock(),rooms=new Set();for(const [socket,s] of [...this.sessions]){let code=0,reason='';if(!s.uuid&&now>=s.expires){code=4001;reason='Authentication timed out';}else if(s.uuid&&(now>=s.keyExpires||now>=s.until)){code=4002;reason='Session expired';}else if(s.uuid&&now-s.at>=LIMITS.staleMs){code=4003;reason='Heartbeat timed out';}if(code){if(s.room)rooms.add(s.room);this.remove(socket,code,reason,false);}}for(const room of rooms)this.broadcast(room);}
  nextDeadline(){let next=Infinity;for(const s of this.sessions.values())next=Math.min(next,s.uuid?Math.min(s.keyExpires,s.until,s.at+LIMITS.staleMs):s.expires);return next;}
  rate(socket,s,kind){const now=this.clock();let okay=take(s.rates,'all',now);if(!take(s.rates,kind,now))okay=false;if(kind==='chat'&&!take(s.rates,'chatMinute',now))okay=false;if(kind!=='ping')this.store.saveRates(s.uuid,s.rates,now);if(!okay){if(now-s.strikeAt>10000){s.strikes=0;s.strikeAt=now;}s.strikes++;this.save(socket,s);this.error(socket,'rate');if(s.strikes>=3)this.remove(socket,4009,'Message rate exceeded');return false;}return true;}
  async receive(socket,raw){
    this.sweep();const s=this.sessions.get(socket);if(!s)return;
    let data;try{data=message(raw);}catch{this.remove(socket,4000,'Invalid message');return;}
    if(!s.uuid){
      if(data.t!=='auth'||s.authenticating){this.remove(socket,4001,'Authentication required');return;}
      s.authenticating=true;this.save(socket,s);
      try{
        const identity=await this.verifier.verify(data,{nonce:s.nonce,expires:s.expires});
        if(this.sessions.get(socket)!==s||this.clock()>=s.expires||this.clock()>=identity.keyExpires)return this.remove(socket,4001,'Authentication expired');
        const prior=[...this.sessions].find(([other,value])=>other!==socket&&value.uuid===identity.uuid);const rates=prior?structuredClone(prior[1].rates):this.store.rates(identity.uuid);
        if(!take(rates,'auth',this.clock())){this.store.saveRates(identity.uuid,rates,this.clock());this.remove(socket,4009,'Reconnect rate exceeded');return;}
        if(prior)this.remove(prior[0],4004,'Connected from another client');
        Object.assign(s,identity,{at:this.clock(),until:Math.min(identity.keyExpires,this.clock()+LIMITS.sessionMs),rates,authenticating:false});this.store.saveRates(s.uuid,s.rates,this.clock());this.save(socket,s);if(!this.send(socket,{t:'ready',v:1,uuid:s.uuid,name:s.name}))this.remove(socket,1001,'Connection unavailable');
      }catch(error){if(['decode','trust','trust_fetch','trust_shape','trust_import','trust_cache','certificate','proof','profile_cache','profile_fetch','profile_trust','profile_signed_fetch','profile_validate','expiry'].includes(error?.authStage))console.warn('PULSE_AUTH_STAGE',error.authStage,Number.isInteger(error?.httpStatus)?error.httpStatus:0,['timeout','request','response','reader','decode','parse'].includes(error?.dependencyStage)?error.dependencyStage:'none',['TypeError','TimeoutError','AbortError','SyntaxError','RangeError','Error'].includes(error?.dependencyError)?error.dependencyError:'none',['validate','request','response','reader','parse','property','property_shape','properties_missing','properties_ambiguous','value_encoding','signature_encoding','signature','payload','freshness','identity'].includes(error?.signedProfileStage)?error.signedProfileStage:'none',['TypeError','TimeoutError','AbortError','SyntaxError','RangeError','Error'].includes(error?.signedProfileError)?error.signedProfileError:'none');this.remove(socket,4001,'Identity could not be verified');}return;
    }
    if(data.t==='auth'){this.remove(socket,4000,'Already authenticated');return;}
    s.at=this.clock();if(!this.rate(socket,s,data.t))return;this.save(socket,s);
    switch(data.t){
      case 'ping':this.send(socket,{t:'pong'});break;
      case 'room':{
        if(data.room&&[...this.sessions.values()].filter(other=>other!==s&&other.uuid&&other.room===data.room).length>=LIMITS.room){this.error(socket,'capacity');break;}
        const before=s.room;s.room=data.room;this.save(socket,s);if(before&&before!==s.room)this.broadcast(before);if(s.room)this.broadcast(s.room);else this.send(socket,this.presence(''));break;
      }
      case 'look':s.look=data.look;this.save(socket,s);if(s.room)this.broadcast(s.room);break;
      case 'chat':{
        if(!s.room){this.error(socket,'room');break;}const text=filterChat(data.text);if(text===null){this.error(socket,'filtered');break;}const body={t:'chat',room:s.room,id:crypto.randomUUID(),uuid:s.uuid,name:s.name,text,at:this.clock()};for(const [other,peer] of [...this.sessions])if(peer.uuid&&peer.room===s.room&&!this.send(other,body))this.remove(other,1001,'Connection unavailable');break;
      }
      case 'score':if(!this.store.score(s.uuid,s.name,data.tier,data.log,data.flight,this.clock()))this.error(socket,'capacity');break;
      case 'boards':this.send(socket,this.store.boards());break;
    }
  }
}
