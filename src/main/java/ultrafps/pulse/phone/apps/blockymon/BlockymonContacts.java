package ultrafps.pulse.phone.apps.blockymon;

import com.google.gson.*;
import java.util.*;
import fr.zeffut.mcphone.client.net.Online;
import fr.zeffut.mcphone.client.ui.PhoneOS;
import ultrafps.pulse.phone.apps.*;

/** Accepted mutual-friend duels over the existing bounded PhonePeers relay. */
public final class BlockymonContacts {
    private static final Gson JSON=new Gson();
    private static long last;
    public static String status="";
    private BlockymonContacts(){}
    private static BlockymonState root(){return PhoneGameStore.get().blockymon;}
    private static BlockymonContactState state(){return root().contacts;}
    private static boolean mutate(java.util.function.Function<BlockymonState,Boolean> change){return Boolean.TRUE.equals(PhoneGameStore.transaction(r->change.apply(r.blockymon)));}
    private static JsonObject message(String type,String id){JsonObject o=new JsonObject();o.addProperty("type",type);o.addProperty("match",id);return o;}
    private static void send(String to,JsonObject body){PhonePeers.send(to,"blockymon",body);}
    private static ArrayList<BlockymonCreature> team(){ArrayList<BlockymonCreature> list=new ArrayList<>();for(var source:root().party()){var c=source.copy();c.level=50;c.xp=0;Arrays.fill(c.genes,7);c.heal();list.add(c);}return list;}
    public static boolean challenge(String number){
        var s=state();if(root().busy()||!root().started()||s.incoming!=null||s.outgoing!=null||PhonePeers.friend(number)==null||!Online.get().isOnline(number)||s.duel!=null&&!s.duel.battle().finished()){status="Finish your current encounter, invitation or friend match first.";return false;}
        var invite=new BlockymonContactState.Invite();invite.id=UUID.randomUUID().toString();invite.host=PhonePeers.me();invite.guest=number;invite.seed=new java.security.SecureRandom().nextLong();invite.expires=System.currentTimeMillis()+60000;invite.team=team();
        if(!mutate(v->{v.contacts.self=invite.host;v.contacts.outgoing=invite;return true;}))return false;dispatchInvite(invite);status="Invitation sent. Your contact can preview both teams.";return true;
    }
    private static void dispatchInvite(BlockymonContactState.Invite invite){var body=message("invite",invite.id);body.add("invite",JSON.toJsonTree(invite));send(invite.guest,body);}
    public static void answer(boolean accept){
        var invite=state().incoming;if(invite==null)return;boolean yes=accept&&!root().busy()&&root().started()&&state().outgoing==null&&(state().duel==null||state().duel.battle().finished())&&invite.expires>System.currentTimeMillis();var own=team();
        if(!mutate(v->{var s=v.contacts;s.incoming=null;if(yes){s.self=invite.guest;s.duel=BlockymonDuel.create(invite.host,invite.guest,invite.team,own,invite.seed,true);s.duel.id=invite.id;s.awaiting=true;s.pending=null;s.lastOwn=null;s.remoteReveal=null;s.remoteCommit="";s.acknowledgedRound=0;s.recorded=false;s.previewReady=false;}return true;}))return;
        var body=message("answer",invite.id);body.addProperty("accept",yes);if(yes)body.add("team",JSON.toJsonTree(own));send(invite.host,body);status=yes?"Waiting for the host to confirm your teams.":"Challenge declined.";last=0;
    }
    public static boolean choose(String kind,int slot){
        String nonce=UUID.randomUUID().toString().replace("-","");
        if(!mutate(v->v.contacts.choose(kind,slot,nonce)))return false;dispatch();return true;
    }
    public static void ready(){mutate(v->{v.contacts.previewReady=true;return true;});sync();}
    public static void cancelInvite(){mutate(v->{v.contacts.outgoing=null;return true;});status="Invitation cancelled locally.";}
    public static void leave(){
        var before=state();if(before.duel==null)return;String id=before.duel.id,other=before.other(),self=before.self;
        if(!mutate(v->{if(!v.contacts.duel.forfeit(self))return false;v.contacts.pending=null;v.contacts.remoteReveal=null;v.contacts.remoteCommit="";record(v);return true;}))return;send(other,message("leave",id));status="Friend match ended.";
    }
    public static boolean dismiss(){return mutate(v->{if(v.contacts.duel==null||!v.contacts.duel.battle().finished())return false;v.contacts=new BlockymonContactState();return true;});}
    private static void record(BlockymonState s){var c=s.contacts;if(c.duel==null||c.recorded||!c.duel.battle().finished())return;c.recorded=true;String result=c.duel.battle().result;boolean won=c.host()?result.equals("win"):result.equals("loss");if(result.equals("tie"))s.friendDraws=Math.min(100000,s.friendDraws+1);else if(won)s.friendWins=Math.min(100000,s.friendWins+1);else s.friendLosses=Math.min(100000,s.friendLosses+1);}
    private static void commit(BlockymonContactState.Choice choice){var s=state();var o=message("commit",s.duel.id);o.addProperty("round",choice.round);o.addProperty("hash",BlockymonContactState.hash(s.duel.id,choice));send(s.other(),o);}
    private static void reveal(BlockymonContactState.Choice choice){var s=state();var o=message("reveal",s.duel.id);o.add("choice",JSON.toJsonTree(choice));send(s.other(),o);}
    private static void sync(){var s=state();if(s.duel==null)return;var o=message("sync",s.duel.id);o.addProperty("round",s.duel.rounds.size());send(s.other(),o);}
    private static void dispatch(){
        var s=state();if(s.duel==null)return;
        if(s.awaiting){var body=message("answer",s.duel.id);body.addProperty("accept",true);body.add("team",JSON.toJsonTree(s.duel.second));send(s.duel.host,body);return;}
        if(!s.duel.forfeitedBy.isEmpty()){send(s.other(),message("leave",s.duel.id));return;}
        if(s.pending!=null){commit(s.pending);if(!s.remoteCommit.isEmpty())reveal(s.pending);}
        if(s.lastOwn!=null&&s.acknowledgedRound<s.duel.rounds.size()){commit(s.lastOwn);reveal(s.lastOwn);}sync();
    }
    public static void tick(){
        if(!PhonePeers.available())return;long now=System.currentTimeMillis();var s=state();
        if(s.incoming!=null&&s.incoming.expires<now)mutate(v->{v.contacts.incoming=null;return true;});
        if(s.outgoing!=null&&s.outgoing.expires<now){mutate(v->{v.contacts.outgoing=null;return true;});status="The invitation expired.";}
        if(s.duel!=null&&s.duel.battle().finished()&&!s.recorded)mutate(v->{record(v);return true;});
        if(now-last<2500)return;last=now;s=state();if(s.duel!=null&&s.recorded&&s.duel.forfeitedBy.isEmpty()&&s.acknowledgedRound>=s.duel.rounds.size())return;if(s.outgoing!=null)dispatchInvite(s.outgoing);else dispatch();
    }
    public static void receive(String from,JsonObject body){
        if(PhonePeers.friend(from)==null||body==null||body.toString().length()>35000)return;
        try{
            String type=body.get("type").getAsString(),id=body.get("match").getAsString();if(!BlockymonContactState.uuid(id))return;var s=state();long now=System.currentTimeMillis();
            if(type.equals("invite")){
                var incoming=JSON.fromJson(body.get("invite"),BlockymonContactState.Invite.class);incoming.validate();
                if(!id.equals(incoming.id)||!from.equals(incoming.host)||!PhonePeers.me().equals(incoming.guest)||incoming.expires<now||incoming.expires>now+65000)return;
                if(s.duel!=null&&s.duel.id.equals(id)){dispatch();return;}if(s.incoming!=null&&s.incoming.id.equals(id))return;
                if(root().busy()||s.incoming!=null||s.outgoing!=null||s.duel!=null&&!s.duel.battle().finished()){var no=message("answer",id);no.addProperty("accept",false);send(from,no);return;}
                if(mutate(v->{v.contacts.incoming=incoming;return true;})){status="A contact invites you to a Blockymon duel.";PhoneOS.get().notify("pulse_blockymon","Blockymon challenge",PhonePeers.friend(from).name()+" invited you. Preview teams before accepting.",()->PhoneOS.get().open("pulse_blockymon"));}return;
            }
            if(type.equals("answer")&&s.outgoing!=null&&s.outgoing.id.equals(id)&&s.outgoing.guest.equals(from)){
                boolean accepted=body.get("accept").getAsBoolean();var invite=s.outgoing;ArrayList<BlockymonCreature> guest=new ArrayList<>();if(accepted){for(var e:body.getAsJsonArray("team"))guest.add(JSON.fromJson(e,BlockymonCreature.class));}
                if(mutate(v->{var c=v.contacts;c.outgoing=null;if(accepted){c.duel=BlockymonDuel.create(invite.host,invite.guest,invite.team,guest,invite.seed,true);c.duel.id=invite.id;c.pending=null;c.lastOwn=null;c.remoteReveal=null;c.remoteCommit="";c.awaiting=false;c.acknowledgedRound=0;c.recorded=false;c.previewReady=false;}return true;})){status=accepted?"Duel connected. Both teams are level 50. Casual results only.":"Your contact declined.";if(accepted)sync();}return;
            }
            s=state();if(s.duel==null||!s.duel.id.equals(id)||!s.other().equals(from))return;
            if(type.equals("answer")){sync();return;}
            if(type.equals("leave")){if(mutate(v->{if(!v.contacts.duel.forfeit(from))return false;v.contacts.pending=null;v.contacts.remoteReveal=null;v.contacts.remoteCommit="";record(v);return true;}))status="Your contact ended the duel.";return;}
            if(type.equals("sync")){
                int round=body.get("round").getAsInt();if(round<0||round>160)return;
                mutate(v->{v.contacts.awaiting=false;v.contacts.acknowledgedRound=Math.max(v.contacts.acknowledgedRound,Math.min(round,v.contacts.duel.rounds.size()));return true;});
                var current=state();if(current.lastOwn!=null&&round<=current.lastOwn.round){commit(current.lastOwn);reveal(current.lastOwn);}return;
            }
            if(type.equals("commit")){
                int round=body.get("round").getAsInt();String hash=body.get("hash").getAsString();
                if(round<state().duel.rounds.size()){sync();return;}
                if(mutate(v->v.contacts.commit(round,hash))&&state().pending!=null)reveal(state().pending);return;
            }
            if(type.equals("reveal")){
                var choice=JSON.fromJson(body.get("choice"),BlockymonContactState.Choice.class);choice.validate();if(choice.round<state().duel.rounds.size()){sync();return;}
                if(mutate(v->{var contact=v.contacts;if(!contact.reveal(choice))return false;if(contact.resolve())record(v);return true;})){sync();status=state().duel.battle().finished()?"Duel complete. Your casual result is saved.":"Turn resolved. Choose your next move.";}
            }
        }catch(RuntimeException invalid){/* Malformed or illegal peer data never changes account state. */}
    }
}
