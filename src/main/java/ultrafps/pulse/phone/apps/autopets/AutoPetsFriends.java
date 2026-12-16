package ultrafps.pulse.phone.apps.autopets;

import ultrafps.pulse.phone.apps.*;
import com.google.gson.*;
import fr.zeffut.mcphone.client.net.Online;
import fr.zeffut.mcphone.client.ui.PhoneOS;
import java.util.*;

/** Accepted casual duels on the existing mutual-contact relay. No ranked claims or wallet payouts. */
public final class AutoPetsFriends {
    private static final Gson JSON=new Gson();private static long lastRetry;public static String status="";
    private AutoPetsFriends(){}
    private static PetDuelState state(){return PhoneGameStore.get().autoPets.duels;}
    private static JsonObject body(String type,String id){JsonObject o=new JsonObject();o.addProperty("type",type);o.addProperty("id",id);return o;}
    private static boolean send(String to,JsonObject data){return PhonePeers.send(to,"autopets",data);}
    private static boolean identity(){return state().self.isEmpty()||state().self.equals(PhonePeers.me());}
    private static ArrayList<Pet> currentTeam(){var run=PhoneGameStore.get().autoPets.run;if(run==null)return null;try{return PetDuelState.freeze(run.team);}catch(IllegalArgumentException e){return null;}}
    private static boolean save(java.util.function.Function<PetDuelState,Boolean> action){return Boolean.TRUE.equals(PhoneGameStore.transaction(s->action.apply(s.autoPets.duels)));}
    private static void invite(PetDuelState.Invitation i){JsonObject o=body("invite",i.id);o.add("invitation",JSON.toJsonTree(i));send(i.guest,o);}
    private static void answer(PetDuelState.Match m){JsonObject o=body("answer",m.invitation.id);o.addProperty("accept",true);o.addProperty("digest",m.invitation.digest());o.add("team",JSON.toJsonTree(m.guests));send(m.invitation.host,o);}
    private static void ack(PetDuelState.Match m){JsonObject o=body("ack",m.invitation.id);o.addProperty("digest",m.invitation.digest());o.addProperty("guestHash",PetDuelState.teamHash(m.guests));send(m.invitation.guest,o);}
    public static boolean challenge(String number){
        if(!identity()){status="Clear the saved duel from the other phone identity first.";return false;}
        if(!PhonePeers.available()||PhonePeers.friend(number)==null||!Online.get().isOnline(number)){status="Choose an online mutual phone contact.";return false;}
        var s=state();if(s.outgoing!=null||s.incoming!=null||s.match!=null&&s.match.awaitingAck){status="Finish the pending invitation first.";return false;}
        var team=currentTeam();if(team==null){status="Build at least one creature in an arena first.";return false;}
        var invitation=new PetDuelState.Invitation();invitation.id=UUID.randomUUID().toString();invitation.host=PhonePeers.me();invitation.guest=number;invitation.seed=new java.security.SecureRandom().nextLong();invitation.expires=System.currentTimeMillis()+60_000;invitation.team=team;
        if(!save(v->{v.self=PhonePeers.me();v.outgoing=invitation;return true;}))return false;invite(invitation);lastRetry=System.currentTimeMillis();status="Challenge sent. Your lineup is frozen for this duel.";return true;
    }
    public static boolean respond(boolean accept){
        var s=state();var i=s.incoming;if(i==null||!identity())return false;
        if(!accept){if(!save(v->{v.incoming=null;return true;}))return false;JsonObject no=body("answer",i.id);no.addProperty("accept",false);send(i.host,no);status="Duel declined.";return true;}
        var team=currentTeam();if(team==null){status="You need a team before accepting.";return false;}
        if(i.expires<System.currentTimeMillis()){save(v->{v.incoming=null;return true;});status="This challenge expired.";return false;}
        var match=PetDuelState.accept(i,team,System.currentTimeMillis());
        if(!save(v->{v.match=match;v.incoming=null;return true;}))return false;answer(match);lastRetry=0;status="Accepted. Waiting for your contact's acknowledgment.";return true;
    }
    public static boolean cancel(){
        var s=state();var outgoing=s.outgoing;var incoming=s.incoming;var pending=s.match!=null&&s.match.awaitingAck?s.match:null;
        if(!save(v->{v.incoming=v.outgoing=null;if(v.match!=null&&v.match.awaitingAck){v.match.awaitingAck=false;v.match.failed=true;}return true;}))return false;
        if(outgoing!=null)send(outgoing.guest,body("cancel",outgoing.id));if(incoming!=null){JsonObject no=body("answer",incoming.id);no.addProperty("accept",false);send(incoming.host,no);}if(pending!=null)send(pending.invitation.host,body("cancel",pending.invitation.id));status="Pending invitation cancelled.";return true;
    }
    public static boolean clearLocal(){if(identity())cancel();return save(v->{v.incoming=v.outgoing=null;v.match=null;v.self=PhonePeers.me();return true;});}
    public static void tick(){
        if(!PhonePeers.available()||!identity())return;long now=System.currentTimeMillis();var s=state();
        if(s.incoming!=null&&s.incoming.expires<now)save(v->{v.incoming=null;return true;});
        if(s.outgoing!=null&&s.outgoing.expires<now){save(v->{v.outgoing=null;return true;});status="The challenge expired.";}
        s=state();if(s.match!=null&&s.match.awaitingAck&&now-s.match.accepted>90_000){save(v->{v.match.awaitingAck=false;v.match.failed=true;return true;});status="Contact did not confirm. No rewards or rating changed.";}
        s=state();if(now-lastRetry<3500)return;
        if(s.outgoing!=null){lastRetry=now;invite(s.outgoing);}else if(s.match!=null&&s.match.awaitingAck){lastRetry=now;answer(s.match);}
    }
    public static void receive(String from,JsonObject data){
        if(PhonePeers.friend(from)==null||data==null||data.toString().length()>12000)return;
        try{
            String type=data.get("type").getAsString(),id=data.get("id").getAsString();if(!AutoPetsState.uuid(id)||!identity())return;var s=state();long now=System.currentTimeMillis();
            if(type.equals("invite")){
                var invitation=JSON.fromJson(data.get("invitation"),PetDuelState.Invitation.class);invitation.validate();
                if(!invitation.id.equals(id)||!invitation.host.equals(from)||!invitation.guest.equals(PhonePeers.me())||invitation.expires<now||invitation.expires>now+65_000)return;
                if(s.match!=null&&s.match.invitation.id.equals(id)){if(s.match.invitation.digest().equals(invitation.digest()))answer(s.match);return;}
                if(s.incoming!=null||s.outgoing!=null||s.match!=null&&s.match.awaitingAck)return;
                if(save(v->{v.self=PhonePeers.me();v.incoming=invitation;return true;})){status="Contact arena challenge received.";var person=PhonePeers.friend(from);PhoneOS.get().notify("pulse_autopets","Team duel",person.name()+" invited you to a casual team battle",()->PhoneOS.get().open("pulse_autopets"));}return;
            }
            if(type.equals("cancel")){
                if(s.incoming!=null&&s.incoming.id.equals(id)&&s.incoming.host.equals(from))save(v->{v.incoming=null;return true;});
                else if(s.outgoing!=null&&s.outgoing.id.equals(id)&&s.outgoing.guest.equals(from))save(v->{v.outgoing=null;return true;});
                else if(s.match!=null&&s.match.invitation.id.equals(id)&&(s.match.host(s.self)?s.match.invitation.guest:s.match.invitation.host).equals(from))save(v->{v.match.awaitingAck=false;v.match.failed=true;return true;});return;
            }
            if(type.equals("answer")){
                if(s.outgoing==null){if(s.match!=null&&s.match.invitation.id.equals(id)&&s.match.invitation.guest.equals(from)&&s.match.host(s.self)&&data.has("team")){var guests=JSON.fromJson(data.get("team"),Pet[].class);if(s.match.invitation.digest().equals(data.get("digest").getAsString())&&PetDuelState.teamHash(Arrays.asList(guests)).equals(PetDuelState.teamHash(s.match.guests)))ack(s.match);}return;}
                var invitation=s.outgoing;if(!invitation.id.equals(id)||!invitation.guest.equals(from)||invitation.expires<now)return;
                if(!data.get("accept").getAsBoolean()){save(v->{v.outgoing=null;return true;});status="Your contact declined the duel.";return;}
                if(!invitation.digest().equals(data.get("digest").getAsString()))return;Pet[] guests=JSON.fromJson(data.get("team"),Pet[].class);var match=PetDuelState.accept(invitation,Arrays.asList(guests),now);match.awaitingAck=false;
                if(save(v->{v.match=match;v.outgoing=null;return true;})){ack(match);status="Casual duel confirmed. Replay is ready.";}return;
            }
            if(type.equals("ack")&&s.match!=null&&s.match.awaitingAck&&s.match.invitation.id.equals(id)&&s.match.invitation.host.equals(from)&&s.match.invitation.digest().equals(data.get("digest").getAsString())&&PetDuelState.teamHash(s.match.guests).equals(data.get("guestHash").getAsString())){
                save(v->{v.match.awaitingAck=false;return true;});status="Casual duel confirmed. Replay is ready.";
            }
        }catch(RuntimeException malformed){/* Reject an invalid contact payload without touching saved progress. */}
    }
}
