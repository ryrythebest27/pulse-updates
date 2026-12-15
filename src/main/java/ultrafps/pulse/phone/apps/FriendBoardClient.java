package ultrafps.pulse.phone.apps;

import com.google.gson.*;
import java.util.*;
import fr.zeffut.mcphone.client.ui.PhoneOS;

/** Casual contact games over the existing mutual-friend phone relay; no new hosted service. */
public final class FriendBoardClient {
    private static final Gson JSON=new Gson();
    private static long lastRetry,lastSync;
    public static String status="";
    private FriendBoardClient(){}
    private static FriendBoardState state(){return PhoneGameStore.get().friendBoards;}
    private static JsonObject message(String type,String id){JsonObject body=new JsonObject();body.addProperty("type",type);body.addProperty("match",id);return body;}
    private static boolean send(String to,JsonObject body){return PhonePeers.send(to,"board",body);}
    public static FriendBoardSession session(String game){var s=state();return s.session!=null&&s.session.game.equals(game)?s.session:null;}
    public static boolean waiting(){var s=state();return s.awaiting||s.pending!=null;}
    public static boolean end(){
        var before=state();if(before.session==null)return false;String match=before.session.id,other=before.session.other(before.self),request=UUID.randomUUID().toString();
        if(!Boolean.TRUE.equals(PhoneGameStore.transaction(s->{var b=s.friendBoards;b.session.apply(request,b.self,"end",0);b.pending=null;b.awaiting=false;return true;})))return false;
        JsonObject body=message("leave",match);body.addProperty("request",request);send(other,body);status="Contact match ended.";return true;
    }
    public static boolean dismiss(){return Boolean.TRUE.equals(PhoneGameStore.transaction(s->{var b=s.friendBoards;if(b.session==null||!b.session.finished()||b.pending!=null)return false;b.session=null;b.awaiting=false;b.ack="";return true;}));}
    public static boolean challenge(String number,String game){
        if(PhonePeers.friend(number)==null||!fr.zeffut.mcphone.client.net.Online.get().isOnline(number)){status="Connect the phone and choose an online contact.";return false;}
        var current=state();if(current.session!=null&&!current.session.finished()){status="Finish your current contact game first.";return false;}
        var invitation=new FriendBoardState.Invite();invitation.id=UUID.randomUUID().toString();invitation.game=game;invitation.host=PhonePeers.me();invitation.guest=number;invitation.seed=new java.security.SecureRandom().nextLong();invitation.expires=System.currentTimeMillis()+45000;
        boolean saved=Boolean.TRUE.equals(PhoneGameStore.transaction(s->{s.friendBoards.self=invitation.host;s.friendBoards.outgoing=invitation;return true;}));
        if(saved){invite(invitation);status="Challenge sent. Waiting for your contact to accept.";}return saved;
    }
    private static void invite(FriendBoardState.Invite invitation){JsonObject body=message("invite",invitation.id);body.add("invite",JSON.toJsonTree(invitation));send(invitation.guest,body);}
    public static void respond(boolean accept){
        var invitation=state().incoming;if(invitation==null)return;
        boolean okay=accept&&invitation.expires>System.currentTimeMillis()&&(state().session==null||state().session.finished());
        if(!Boolean.TRUE.equals(PhoneGameStore.transaction(s->{var v=s.friendBoards;v.incoming=null;if(okay){v.self=PhonePeers.me();v.session=invitation.session();v.awaiting=true;v.pending=null;v.ack="";}return true;})))return;
        JsonObject body=message("answer",invitation.id);body.addProperty("accept",okay);send(invitation.host,body);status=okay?"Connecting to your contact's board…":"Challenge declined.";lastRetry=0;
    }
    public static boolean action(String kind,int cell){
        var saved=state();if(saved.session==null||saved.pending!=null||saved.awaiting||!PhonePeers.available()){status="Waiting for your contact connection.";return false;}
        var command=new FriendBoardState.Pending();command.id=UUID.randomUUID().toString();command.kind=kind;command.cell=cell;
        if(saved.session.host.equals(saved.self))return apply(saved.self,command);
        if(!Boolean.TRUE.equals(PhoneGameStore.transaction(s->{s.friendBoards.pending=command;return true;})))return false;
        lastRetry=0;dispatch();return true;
    }
    private static boolean apply(String player,FriendBoardState.Pending command){
        boolean[] changed={false};
        boolean saved=Boolean.TRUE.equals(PhoneGameStore.transaction(s->{var v=s.friendBoards;changed[0]=v.session.apply(command.id,player,command.kind,command.cell);v.ack=command.id;return true;}));
        if(saved)snapshot();return saved&&changed[0];
    }
    private static void snapshot(){
        var v=state();if(v.session==null||!v.session.host.equals(v.self))return;
        JsonObject body=message("state",v.session.id);body.addProperty("ack",v.ack);body.add("session",JSON.toJsonTree(v.session));PhonePeers.sendLatest(v.session.guest,"board_state",body);
    }
    private static void dispatch(){
        var v=state();if(v.session==null)return;
        JsonObject body;
        if(v.awaiting){body=message("answer",v.session.id);body.addProperty("accept",true);}
        else if(v.pending!=null){body=message("command",v.session.id);body.add("command",JSON.toJsonTree(v.pending));}
        else body=message("sync",v.session.id);
        send(v.session.other(v.self),body);
    }
    public static void tick(){
        if(!PhonePeers.available())return;long now=System.currentTimeMillis();var v=state();
        if(v.incoming!=null&&v.incoming.expires<now)PhoneGameStore.transaction(s->{s.friendBoards.incoming=null;return true;});
        if(v.outgoing!=null&&v.outgoing.expires<now){PhoneGameStore.transaction(s->{s.friendBoards.outgoing=null;return true;});status="The challenge expired.";}
        v=state();
        if(v.outgoing!=null&&now-lastRetry>4000){lastRetry=now;invite(v.outgoing);}
        else if(v.session!=null&&(v.pending!=null||v.awaiting)&&now-lastRetry>2000){lastRetry=now;dispatch();}
        else if(v.session!=null&&!v.session.host.equals(v.self)&&now-lastSync>10000){lastSync=now;dispatch();}
    }
    public static void receive(String from,JsonObject body){
        if(PhonePeers.friend(from)==null||body.toString().length()>200000)return;
        String type=body.get("type").getAsString(),match=body.get("match").getAsString();if(!FriendBoardSession.uuid(match))return;
        var v=state();long now=System.currentTimeMillis();
        if(type.equals("invite")){
            var incoming=JSON.fromJson(body.get("invite"),FriendBoardState.Invite.class);incoming.validate();
            if(!incoming.id.equals(match)||!incoming.host.equals(from)||!incoming.guest.equals(PhonePeers.me())||incoming.expires<now||incoming.expires>now+60000)return;
            if(v.session!=null&&v.session.id.equals(match)){JsonObject answer=message("answer",match);answer.addProperty("accept",true);send(from,answer);return;}
            if(v.incoming!=null&&v.incoming.id.equals(match))return;
            if(v.incoming!=null||v.session!=null&&!v.session.finished()){JsonObject no=message("answer",match);no.addProperty("accept",false);send(from,no);return;}
            if(Boolean.TRUE.equals(PhoneGameStore.transaction(s->{s.friendBoards.incoming=incoming;return true;}))){var p=PhonePeers.friend(from);PhoneOS.get().notify("pulse_games","Game challenge",p.name()+" invited you to "+(incoming.game.equals("mines")?"Minesweeper":"Connect Four"),()->PhoneOS.get().open("pulse_"+incoming.game));}return;
        }
        if(type.equals("answer")&&v.outgoing!=null&&v.outgoing.id.equals(match)&&v.outgoing.guest.equals(from)){
            boolean yes=body.get("accept").getAsBoolean();var invitation=v.outgoing;
            if(Boolean.TRUE.equals(PhoneGameStore.transaction(s->{var b=s.friendBoards;b.outgoing=null;if(yes){b.session=invitation.session();b.self=invitation.host;b.awaiting=false;b.pending=null;b.ack="";}return true;}))){status=yes?"Contact game connected.":"Your contact declined the challenge.";if(yes)snapshot();}return;
        }
        v=state();if(v.session==null||!v.session.id.equals(match)||!v.session.other(v.self).equals(from))return;
        if(type.equals("leave")){String request=body.get("request").getAsString();if(!FriendBoardSession.uuid(request))return;PhoneGameStore.transaction(s->{var b=s.friendBoards;b.session.apply(request,from,"end",0);b.pending=null;b.awaiting=false;return true;});status="Your contact ended this match.";return;}
        if(v.session.host.equals(v.self)){
            if(type.equals("command")){var command=JSON.fromJson(body.get("command"),FriendBoardState.Pending.class);command.validate();apply(from,command);}
            else if(type.equals("sync")||type.equals("answer"))snapshot();return;
        }
        if(!type.equals("state"))return;
        FriendBoardSession incoming=JSON.fromJson(body.get("session"),FriendBoardSession.class);incoming.validate();if(!incoming.extendsHistory(v.session))return;
        String ack=body.get("ack").getAsString();if(!ack.isEmpty()&&!FriendBoardSession.uuid(ack))return;
        if(Boolean.TRUE.equals(PhoneGameStore.transaction(s->{var b=s.friendBoards;b.session=incoming;b.awaiting=false;if(b.pending!=null&&(b.pending.id.equals(ack)||incoming.moves.stream().anyMatch(move->move.id.equals(b.pending.id))))b.pending=null;return true;})))status="Contact game connected.";
    }
}
