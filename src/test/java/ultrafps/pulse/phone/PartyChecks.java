package ultrafps.pulse.phone;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import ultrafps.pulse.phone.apps.*;
import ultrafps.pulse.phone.apps.party.*;
import ultrafps.pulse.chess.ChessWire;

/** Deterministic authority/hidden-information tests and complete simulated matches. */
public final class PartyChecks {
    private static final Gson JSON=new Gson();private static int checks;
    private static final String A="1111111111",B="2222222222",C="3333333333";
    private static void yes(boolean okay,String why){checks++;if(!okay)throw new AssertionError(why);}
    private static void rejects(Runnable action,String why){boolean bad=false;try{action.run();}catch(RuntimeException e){bad=true;}yes(bad,why);}
    private static PartyCommand command(PartyHost h,String who,String kind){PartyCommand c=new PartyCommand();c.sequence=h.project(who,0).nextSequence;c.kind=kind;return c;}
    private static PartyHost two(long seed){PartyHost h=new PartyHost(A,"Amber",0);var i=h.invite(B,"Birch",0);yes(i!=null&&h.answer(B,i.token,true,"Birch",1),"Invitation accepted");var ready=command(h,B,"ready");ready.ready=true;yes(h.execute(B,ready,2).result.equals("accepted"),"Guest becomes ready");yes(h.start(seed,3),"Two humans start");return h;}
    public static void main(String[] args)throws Exception{lobby();privacy();replaysAndRules();timeouts();validation();saved(Path.of(args[0]));simulations();System.out.println("UNO PARTY CHECKS="+checks+" PASS");}
    private static void lobby(){
        PartyHost h=new PartyHost(A,"Amber",0);yes(!h.start(31,0),"One seat cannot start");PartyInvite b=h.invite(B,"Birch",0);yes(b!=null&&!h.start(31,0),"Pending invitation blocks deal");yes(!h.answer(B,UUID.randomUUID().toString(),true,"Birch",2),"Wrong invitation token rejected");yes(!h.answer(C,b.token,true,"Cedar",2),"Wrong recipient cannot accept");yes(h.answer(B,b.token,true,"Birch",2)&&h.seats.size()==2,"Explicit acceptance adds seat");yes(h.answer(B,b.token,true,"Birch",3)&&h.seats.size()==2,"Duplicate acceptance idempotent");yes(!h.start(31,3),"Unready guest blocks start");
        var ready=command(h,B,"ready");ready.ready=true;h.execute(B,ready,4);for(int i=0;i<6;i++)yes(h.addBot(4),"Bot seat added");yes(h.seats.size()==8&&!h.addBot(4)&&h.invite(C,"Cedar",4)==null,"Eight-seat reservation limit");yes(h.start(31,5),"Ready human and bot table deals");h.validate();
        PartyHost decline=new PartyHost(A,"Amber",0);var i=decline.invite(B,"Birch",0);yes(decline.answer(B,i.token,false,"Birch",1)&&decline.seats.size()==1&&decline.invitations.isEmpty(),"Decline removes reservation");var expire=decline.invite(B,"Birch",1);yes(decline.maintain(70000)&&decline.invitations.isEmpty()&&!decline.answer(B,expire.token,true,"Birch",70000),"Expired invitation cannot join");
        PartyHost local=new PartyHost("local:0123456789abcdef","You",0);yes(local.addBot(0)&&local.bind(A)&&local.owner.equals(A)&&local.seats.getFirst().number.equals(A),"Offline bot lobby can bind before contact invite");yes(!local.bind(B),"Bound phone identity is stable");
        PartyHost churn=new PartyHost(A,"Amber",0);for(int n=0;n<75;n++){String number=String.format("%010d",5000000000L+n);var invitation=churn.invite(number,"Guest",0);yes(churn.answer(number,invitation.token,true,"Guest",1)&&churn.kick(number),"Invited guest can leave a reusable lobby");churn.validate();}yes(churn.retired.size()==64,"Retired seat notification history remains bounded after many guests");
        PartyHost boundary=new PartyHost(A,"Amber",1000);boundary.addBot(1000);boundary.round=Integer.MAX_VALUE;boundary.validate();boundary=JSON.fromJson(JSON.toJson(boundary),PartyHost.class);yes(boundary.start(13,1000)&&boundary.round==Integer.MAX_VALUE,"Imported maximum round number saturates while a new match starts");boundary.validate();yes(PartyWire.readView(PartyWire.state(boundary.project(A,1000))).round==Integer.MAX_VALUE,"Maximum round remains a valid projected and saved value");
    }
    private static void privacy()throws Exception{
        PartyHost h=two(31);h.phase="lobby";h.game=null;var invitation=h.invite(C,"Cedar",5);h.answer(C,invitation.token,true,"Cedar",6);var ready=command(h,C,"ready");ready.ready=true;h.execute(C,ready,7);h.addBot(7);h.start(7841,8);
        for(String recipient:List.of(A,B,C)){
            PartyView view=h.project(recipient,9);view.validate();yes(view.hand.equals(h.game.hands.get(h.seat(recipient))),"Only recipient's actual cards projected");for(int i=0;i<h.seats.size();i++)yes(view.seats.get(i).count==h.game.hands.get(i).size(),"Other hands reduced to counts");
            JsonObject packet=PartyWire.state(view);yes(PartyWire.header(packet).equals("state"),"Typed snapshot");PartyView decoded=PartyWire.readView(packet);yes(decoded.hand.equals(view.hand)&&decoded.recipient.equals(recipient),"Snapshot round trip");
            var object=packet.getAsJsonObject("view");for(String forbidden:List.of("game","deck","hands","seed","shuffleCount","discard","players","acceptedTokens","requests"))yes(!object.has(forbidden),"Private host field omitted "+forbidden);
            for(var seat:object.getAsJsonArray("seats")){yes(seat.getAsJsonObject().keySet().equals(Set.of("name","bot","ready","connected","count")),"Public seat has no contact/engine identifier");}
            for(String other:List.of(B,C))if(!other.equals(recipient))yes(!packet.toString().contains(other),"Other guests' phone numbers hidden");
            var chunks=ChessWire.encode(packet.toString());yes(chunks.size()<=3,"Projected snapshot fits small relay budget");yes(PartyWire.readView(JsonParser.parseString(ChessWire.decode(chunks)).getAsJsonObject()).hand.equals(view.hand),"Actual frame codec preserves private projection");
        }
        JsonObject attack=PartyWire.state(h.project(B,9));attack.getAsJsonObject("view").add("deck",JSON.toJsonTree(h.game.deck));rejects(()->PartyWire.readView(attack),"Extra hidden fields rejected even from a host");
        PartyHost unknown=two(31);yes(unknown.project(C,9)==null,"Uninvited outsider receives no projection");
    }
    private static void replaysAndRules(){
        PartyHost h=two(31);h.game.turn=1;PartyCommand draw=command(h,B,"draw");String before=JSON.toJson(h.game);PartyHost.Ack ack=h.execute(B,draw,10);yes(ack.result.equals("accepted")&&!JSON.toJson(h.game).equals(before),"Draw command changes game once");String after=JSON.toJson(h.game);h.execute(B,draw,11);yes(JSON.toJson(h.game).equals(after),"Duplicate draw cannot draw twice");
        PartyCommand modified=JSON.fromJson(JSON.toJson(draw),PartyCommand.class);modified.kind="pass";yes(h.execute(B,modified,12).result.equals("conflicting_replay")&&JSON.toJson(h.game).equals(after),"Same sequence/ID cannot change body");
        PartyCommand reused=JSON.fromJson(JSON.toJson(draw),PartyCommand.class);reused.sequence++;yes(h.execute(B,reused,13).result.equals("replayed_id")&&JSON.toJson(h.game).equals(after),"Processed request ID cannot be reused at a new sequence");
        PartyCommand out=command(h,B,"draw");out.sequence+=2;long seq=h.project(B,13).ackSequence;h.execute(B,out,14);yes(h.project(B,14).ackSequence==seq&&JSON.toJson(h.game).equals(after),"Out-of-order command neither advances nor mutates");
        PartyCommand outsider=command(h,A,"draw");yes(h.execute(C,outsider,15)==null&&JSON.toJson(h.game).equals(after),"Authenticated outsider cannot control a seat");
        PartyCommand hostOnly=command(h,B,"start");rejects(()->h.execute(B,hostOnly,16),"Guests cannot issue start/kick host actions");
        for(int seed=0;seed<50;seed++){
            PartyHost table=two(seed);var view=table.project(A,4);for(int card:view.hand)yes(view.legal.contains(card)==table.game.legal(0,card),"Projected legality matches actual engine");
            if(view.legal.contains(104))yes(view.hand.stream().noneMatch(card->UnoGame.cardColor(card)==view.color),"Wild draw4 requires no active-color card");
        }
        PartyHost missed=two(40);int top=missed.game.top(),keep=missed.game.hands.get(0).getFirst();ArrayList<Integer> all=new ArrayList<>();all.addAll(missed.game.deck);all.addAll(missed.game.discard);for(var hand:missed.game.hands)all.addAll(hand);all.remove(Integer.valueOf(top));all.remove(Integer.valueOf(keep));missed.game.hands.get(0).clear();missed.game.hands.get(0).add(keep);missed.game.hands.get(1).clear();missed.game.hands.get(1).addAll(all.subList(0,7));missed.game.deck.clear();missed.game.deck.addAll(all.subList(7,all.size()));missed.game.discard.clear();missed.game.discard.add(top);missed.game.declared[0]=false;missed.game.unoVulnerable=0;missed.game.turn=1;missed.game.validate();
        PartyView vulnerability=missed.project(B,4);yes(vulnerability.catchable==0,"Missed UNO exposed as public catch target");var catchIt=command(missed,B,"catch");catchIt.target=0;yes(missed.execute(B,catchIt,5).result.equals("accepted")&&missed.game.hands.get(0).size()==3,"Missed UNO adds exactly two cards");
    }
    private static void timeouts(){
        PartyHost h=two(31);yes(h.waitingFor(21010)==1,"Missing participant pauses after20seconds");yes(!h.bot(21010),"Bots do not advance a disconnected table");yes(!h.replaceWithBot(B,5),"Connected participant cannot be replaced");String key=h.seats.get(1).key;yes(h.replaceWithBot(B,21010)&&h.seats.get(1).bot&&h.game.players[1].equals(key),"Explicit replacement retains that seat's existing hand");yes(h.project(B,21011)==null&&h.retired.contains(B),"Replaced guest loses access to bot's later private cards");h.validate();
        PartyHost expired=two(43);yes(expired.maintain(180010)&&expired.phase.equals("ended"),"Three-minute disconnect ends saved table");
        PartyHost grace=two(8);grace.heard(B,15000);yes(grace.waitingFor(21000)==-1,"Heartbeat resumes table");
    }
    private static void validation(){
        PartyHost h=two(21);var packet=PartyWire.state(h.project(B,4));JsonObject bad=packet.deepCopy();bad.getAsJsonObject("view").addProperty("phase","won");rejects(()->PartyWire.readView(bad),"Won phase requires a winner");JsonObject fractional=packet.deepCopy();fractional.getAsJsonObject("view").addProperty("nextSequence",1.5);rejects(()->PartyWire.readView(fractional),"Fractional sequence rejected");
        JsonObject typed=packet.deepCopy();typed.getAsJsonObject("view").getAsJsonArray("hand").set(0,new JsonPrimitive(new java.math.BigDecimal("1e10000")));rejects(()->PartyWire.readView(typed),"Huge numeric card cannot wrap to a valid integer");
        JsonObject body=PartyWire.base("sync",h.id);body.add("game",JSON.toJsonTree(h.game));rejects(()->PartyWire.header(body),"Unexpected protocol fields rejected");
        PartyState guest=new PartyState();guest.self=B;guest.view=h.project(B,4);guest.membershipToken=h.acceptedTokens.get(B);guest.pending=command(h,B,"draw");guest.validate();guest.pending.sequence+=2;rejects(guest::validate,"Saved future command sequence rejected");
    }
    private static void saved(Path path)throws Exception{
        Files.createDirectories(path);PartyHost host=two(278);host.game.turn=1;PartyState guest=new PartyState();guest.self=B;guest.view=host.project(B,4);guest.membershipToken=host.acceptedTokens.get(B);guest.pending=command(host,B,"draw");guest.validate();PartyCommand pending=guest.pending;
        host.execute(B,pending,5);String game=JSON.toJson(host.game);PartyHost resumed=JSON.fromJson(JSON.toJson(host),PartyHost.class);resumed.validate();PartyState rejoined=JSON.fromJson(JSON.toJson(guest),PartyState.class);rejoined.validate();resumed.execute(B,rejoined.pending,6);yes(JSON.toJson(resumed.game).equals(game),"Host and guest restart cannot repeat a lost-ack draw");yes(resumed.project(B,7).ackId.equals(pending.id),"Persistent ack resolves guest retry");
        String guestJson=JSON.toJson(guest);yes(!guestJson.contains("\"game\"")&&!guestJson.contains("\"deck\"")&&!guestJson.contains("\"seed\""),"Guest saved state never contains authoritative private deck");
        LocalSaveFile<PartyHost> disk=new LocalSaveFile<>(path.resolve("host-"+UUID.randomUUID()+".json"),PartyHost.class,()->new PartyHost(A,"Amber",0),PartyHost::validate);disk.load();yes(disk.save(resumed),"Host table written through real atomic save helper");PartyHost loaded=disk.load();yes(JSON.toJson(loaded.game).equals(game)&&loaded.requests.equals(resumed.requests),"Private deck and replay IDs resume exactly");
        LocalSaveFile<PartyState> client=new LocalSaveFile<>(path.resolve("guest-"+UUID.randomUUID()+".json"),PartyState.class,PartyState::new,PartyState::validate);client.load();yes(client.save(guest)&&client.load().pending.id.equals(pending.id),"Pending command survives guest disk reload");
        guest.view=null;guest.pending=null;guest.membershipToken="";guest.departure=new PartyDeparture();guest.departure.host=A;guest.departure.party=host.id;guest.departure.token=host.acceptedTokens.get(B);guest.departure.expires=60000;guest.validate();yes(client.save(guest)&&client.load().departure.token.equals(guest.departure.token),"Departures survive a lost send without retaining any private hand");
    }
    private static PartyCommand strategic(PartyHost h,String number,long now){var view=h.project(number,now);PartyCommand c=command(h,number,view.legal.isEmpty()?view.canPass?"pass":"draw":"play");if(!view.legal.isEmpty()){c.card=view.legal.getFirst();int[] counts=new int[4];for(int card:view.hand)if(UnoGame.cardColor(card)>=0)counts[UnoGame.cardColor(card)]++;for(int i=1;i<4;i++)if(counts[i]>counts[c.color])c.color=i;c.uno=true;}return c;}
    private static void simulations(){int finished=0;for(int seats=2;seats<=8;seats++)for(int seed=0;seed<24;seed++){
        PartyHost host=new PartyHost(A,"Amber",0);for(int i=1;i<seats;i++)host.addBot(0);host.start(seed*104729L+seats,1);long now=2;int actions=0;
        while(host.phase.equals("playing")&&actions++<5000){now+=50;if(host.seats.get(host.game.turn).bot)host.bot(now);else host.execute(A,strategic(host,A,now),now);host.validate();var snapshot=host.project(A,now);snapshot.validate();if(actions%31==0){host=JSON.fromJson(JSON.toJson(host),PartyHost.class);host.validate();}}
        yes(host.phase.equals("won")&&host.game.winner>=0,"Complete party with "+seats+" seats, seed "+seed);yes(host.requests.size()<=8192,"Bounded idempotency history");finished++;
        if(seed==0){yes(host.rematch()&&host.game==null&&host.phase.equals("lobby"),"Rematch returns to ready lobby");yes(host.start(seed+9000,now+1),"Saved roster starts a fresh shuffled round");}
    }System.out.println("PARTY_SIMULATIONS completed="+finished+" tables,2..8seats,periodic save/resume");}
}
