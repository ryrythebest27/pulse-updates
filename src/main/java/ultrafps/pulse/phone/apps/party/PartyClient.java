package ultrafps.pulse.phone.apps.party;

import com.google.gson.*;
import fr.zeffut.mcphone.client.net.Online;
import fr.zeffut.mcphone.client.ui.PhoneOS;
import net.minecraft.client.Minecraft;
import ultrafps.pulse.phone.apps.*;
import java.util.*;

/** Host-star transport. Guest requests and acknowledgments survive reconnect/save/resume. */
public final class PartyClient {
    private static long retryAt,syncAt,botAt,broadcastAt,departAt;
    private static String loaded="";
    private PartyClient(){}
    private static PartyState state(){return PhoneGameStore.get().party;}
    private static boolean save(java.util.function.Function<PartyState,Boolean> action){return Boolean.TRUE.equals(PhoneGameStore.transaction(root->action.apply(root.party)));}
    private static String actual(){return PhonePeers.available()?PhonePeers.me():"";}
    private static boolean identity(){var s=state();return !PhonePeers.available()||s.self.equals(actual())||s.isHost()&&s.self.startsWith("local:")&&!s.host.hasHumans();}
    private static String display(String value){if(value==null)return "Player";String clean=value.replaceAll("[\\p{Cntrl}§]","");return clean.isBlank()?"Player":clean.substring(0,Math.min(24,clean.length()));}
    private static String selfName(){return display(Minecraft.getInstance().getUser().getName());}
    public static PartyView view(){return state().current(System.currentTimeMillis());}
    public static String status(){return state().status;}
    public static boolean create(){
        var before=state();if(before.busy()){before.status="Leave the current table before starting another.";return false;}
        String who=actual();if(who.isEmpty())who="local:"+Minecraft.getInstance().getUser().getProfileId().toString().replace("-","").substring(0,16);String self=who;long now=System.currentTimeMillis();
        boolean okay=save(s->{s.self=self;s.host=new PartyHost(self,selfName(),now);s.view=null;s.incoming=s.joining=null;s.pending=null;s.membershipToken="";s.status="Invite contacts or add bots. Mark ready, then start.";return true;});if(okay){loaded="";broadcastAt=0;}return okay;
    }
    public static boolean addBot(){boolean okay=save(s->s.isHost()&&s.host.addBot(System.currentTimeMillis()));if(okay)broadcast();return okay;}
    public static boolean removeBot(int index){boolean result=save(s->s.isHost()&&s.host.removeBot(index));if(result)broadcast();return result;}
    public static boolean invite(String number){
        var friend=PhonePeers.friend(number);if(friend==null||!Online.get().isOnline(number)){state().status="Choose an online phone contact.";return false;}
        String me=actual();PartyInvite[] sent={null};boolean okay=save(s->{if(!s.isHost())return false;if(s.self.startsWith("local:")){if(!s.host.bind(me))return false;s.self=me;}if(!s.self.equals(me))return false;sent[0]=s.host.invite(number,display(friend.name()),System.currentTimeMillis());return sent[0]!=null;});
        if(okay){send(number,PartyWire.invite(sent[0]));broadcast();}return okay;
    }
    public static boolean cancelInvite(String number){boolean okay=save(s->s.isHost()&&s.host.cancelInvite(number));if(okay){closed(number,state().host.id,"The invitation was cancelled by the host.");broadcast();}return okay;}
    public static boolean kick(String number){boolean okay=save(s->s.isHost()&&s.host.kick(number));if(okay){closed(number,state().host.id,"Removed from the lobby by the host.");broadcast();}return okay;}
    public static boolean replace(String number){boolean okay=save(s->s.isHost()&&s.host.replaceWithBot(number,System.currentTimeMillis()));if(okay){closed(number,state().host.id,"Your disconnected seat was replaced by a bot.");broadcast();}return okay;}
    public static boolean start(){boolean okay=save(s->s.isHost()&&s.host.start(new java.security.SecureRandom().nextLong(),System.currentTimeMillis()));if(okay){botAt=System.currentTimeMillis()+950;broadcast();}else state().status="Need 2–8 players, every human online and ready, and no pending invitations.";return okay;}
    public static boolean rematch(){boolean okay=save(s->s.isHost()&&s.host.rematch());if(okay)broadcast();return okay;}
    public static void answer(boolean accepted){
        var invitation=state().incoming;if(invitation==null)return;long now=System.currentTimeMillis();boolean yes=accepted&&invitation.expires>now&&!state().busy()&&identity();
        if(!save(s->{s.incoming=null;if(yes){s.host=null;s.view=null;s.pending=null;s.joining=invitation;s.membershipToken=invitation.token;s.lastHostAt=now;s.status="Accepted. Waiting for the host to confirm your seat.";}else s.status="Invitation declined.";return true;}))return;
        JsonObject body=PartyWire.base("answer",invitation.party);body.addProperty("token",invitation.token);body.addProperty("accept",yes);send(invitation.host,body);retryAt=0;
    }
    public static boolean action(String kind,int card,int color,int target,boolean uno,boolean ready){
        if(!identity()){state().status="This table belongs to a different phone account. Leave it to start a new party.";return false;}
        var before=state();var view=before.current(System.currentTimeMillis());if(view==null||before.pending!=null)return false;
        PartyCommand command=new PartyCommand();command.kind=kind;command.card=card;command.color=color;command.target=target;command.uno=uno;command.ready=ready;command.sequence=view.nextSequence;command.validate();
        if(before.isHost()){
            boolean okay=save(s->{var ack=s.host.execute(s.self,command,System.currentTimeMillis());s.status=ack!=null&&ack.result.equals("accepted")?"":ack==null?"Action not available.":ack.result.replace('_',' ');return ack!=null;});if(okay)broadcast();return okay;
        }
        if(!PhonePeers.available()){before.status="Your action waits for the phone connection.";}
        if(!save(s->{s.pending=command;s.status="Waiting for the host…";return true;}))return false;dispatch();retryAt=System.currentTimeMillis()+2200;return true;
    }
    public static boolean leave(){
        var s=state();String host=s.host!=null?s.host.owner:s.view!=null?s.view.host:s.joining!=null?s.joining.host:null,party=s.host!=null?s.host.id:s.view!=null?s.view.party:s.joining!=null?s.joining.party:null;
        if(s.isHost()){var invitations=new ArrayList<>(s.host.invitations.keySet());if(!save(v->{v.host.end("The host ended this party.");v.host.invitations.clear();v.status="Party ended. Your table remains saved until you start another.";return true;}))return false;broadcast();for(String number:invitations)closed(number,party,"The host ended this party.");return true;}
        String token=s.joining!=null?s.joining.token:s.membershipToken;
        PartyDeparture departure=null;if(PartyHost.number(host)&&party!=null&&PartyHost.uuid(token)){departure=new PartyDeparture();departure.host=host;departure.party=party;departure.token=token;departure.expires=System.currentTimeMillis()+60000;}
        PartyDeparture pendingDeparture=departure;
        boolean okay=save(v->{v.view=null;v.joining=null;v.incoming=null;v.pending=null;v.membershipToken="";v.departure=pendingDeparture;v.status="You left the party.";return true;});if(okay){departAt=0;sendDeparture();}return okay;
    }
    private static boolean send(String to,JsonObject body){return PhonePeers.sendLatest(to,"party",body);}
    private static void closed(String to,String party,String reason){JsonObject body=PartyWire.base("closed",party);body.addProperty("reason",reason);send(to,body);}
    private static void sendView(String to,PartyHost.Ack override){var s=state();if(!s.isHost())return;var view=s.host.project(to,System.currentTimeMillis());if(view==null){if(s.host.retired.contains(to))closed(to,s.host.id,"Your seat is no longer active in this party.");return;}if(override!=null&&override.sequence==view.ackSequence&&override.id.equals(view.ackId))view.ackResult=override.result;send(to,PartyWire.state(view));}
    private static void broadcast(){var s=state();if(!s.isHost()||!PhonePeers.available())return;broadcastAt=System.currentTimeMillis()+8000;for(var seat:s.host.seats)if(!seat.bot&&!seat.number.equals(s.self))sendView(seat.number,null);}
    private static void dispatch(){var s=state();if(s.joining!=null){var i=s.joining;JsonObject body=PartyWire.base("answer",i.party);body.addProperty("token",i.token);body.addProperty("accept",true);send(i.host,body);}else if(s.view!=null){if(s.pending!=null)send(s.view.host,PartyWire.command(s.view.party,s.pending));else send(s.view.host,PartyWire.base("sync",s.view.party));}}
    private static void sendDeparture(){var d=state().departure;if(d==null)return;JsonObject body=PartyWire.base("depart",d.party);body.addProperty("token",d.token);send(d.host,body);departAt=System.currentTimeMillis()+2200;}
    public static void tick(){
        var s=state();long now=System.currentTimeMillis();if(s.self.isEmpty()&&PhonePeers.available()){save(v->{v.self=actual();return true;});s=state();}
        String key=s.host!=null?s.host.id:s.view!=null?s.view.party:s.joining!=null?s.joining.party:"";
        if(!key.equals(loaded)){loaded=key;retryAt=syncAt=botAt=broadcastAt=0;if(s.isHost())save(v->{for(var seat:v.host.seats)if(!seat.bot&&!seat.number.equals(v.self))seat.heard=now-20001;return true;});else if(s.view!=null)save(v->{v.lastHostAt=now;return true;});s=state();}
        if(!identity())return;
        if(s.departure!=null){if(s.departure.expires<now)save(v->{v.departure=null;return true;});else if(PhonePeers.available()&&now>=departAt)sendDeparture();}
        if(s.incoming!=null&&s.incoming.expires<now)save(v->{v.incoming=null;v.status="Party invitation expired.";return true;});
        if(s.joining!=null&&s.joining.expires+15000<now)save(v->{v.joining=null;v.status="The host did not confirm your seat. You can try another invitation.";return true;});
        s=state();if(s.isHost()){
            if(s.host.invitations.values().stream().anyMatch(i->i.expires<now)||s.host.timedOut(now)){if(save(v->v.host.maintain(now)))broadcast();}
            if(now>=botAt&&s.host.phase.equals("playing")&&s.host.game!=null&&s.host.seats.get(s.host.game.turn).bot&&s.host.waitingFor(now)<0){botAt=now+950;if(save(v->v.host.bot(now)))broadcast();}
            if(PhonePeers.available()&&now>=broadcastAt){broadcast();for(var i:s.host.invitations.values())send(i.to,PartyWire.invite(i));}
        }else if(s.view!=null&&!s.view.phase.equals("ended")||s.joining!=null){
            if(PhonePeers.available()&&((s.pending!=null||s.joining!=null)&&now>=retryAt||s.pending==null&&s.joining==null&&now>=syncAt)){dispatch();retryAt=now+2200;syncAt=now+8000;}
            if(s.view!=null&&!s.view.phase.equals("ended")&&now-s.lastHostAt>180000)save(v->{v.view=null;v.pending=null;v.membershipToken="";v.status="Host unavailable for three minutes. This table has ended.";return true;});
        }
    }
    public static void receive(String from,JsonObject body){
        if(PhonePeers.friend(from)==null)return;
        try{
            String type=PartyWire.header(body),party=PartyWire.text(body,"party",36);long now=System.currentTimeMillis();var s=state();
            if(type.equals("closed")&&s.departure!=null&&s.departure.host.equals(from)&&s.departure.party.equals(party)){PartyWire.text(body,"reason",160);save(v->{v.departure=null;return true;});return;}
            if(type.equals("invite")){
                PartyInvite invite=PartyWire.readInvite(body);String me=actual();if(!invite.party.equals(party)||!invite.host.equals(from)||!invite.to.equals(me)||invite.expires<now||invite.expires>now+65000)return;
                if(s.view!=null&&s.view.party.equals(party)&&s.view.host.equals(from)){dispatch();return;}if(s.joining!=null&&s.joining.party.equals(party))return;
                if(s.busy()||s.incoming!=null)return;
                if(save(v->{if(v.self.isEmpty())v.self=me;if(!v.self.equals(me))return false;v.incoming=invite;return true;}))PhoneOS.get().notify("pulse_party","UNO party",invite.hostName+" invited you to a card party.",()->PhoneOS.get().open("pulse_party"));return;
            }
            if(s.isHost()&&s.host.id.equals(party)){
                if(type.equals("answer")){String token=PartyWire.text(body,"token",36);boolean accepted=PartyWire.bool(body,"accept");var friend=PhonePeers.friend(from);if(save(v->v.host.answer(from,token,accepted,display(friend.name()),now))){if(accepted)sendView(from,null);broadcast();}else if(accepted)closed(from,party,"The invitation expired or the lobby changed.");}
                else if(type.equals("command")){PartyCommand command=PartyWire.readCommand(body);PartyHost.Ack[] ack={null};if(save(v->{ack[0]=v.host.execute(from,command,now);return ack[0]!=null;})){broadcast();if(command.kind.equals("leave"))closed(from,party,"You left the party.");else sendView(from,ack[0]);}}
                else if(type.equals("sync")){if(s.host.seat(from)>=0){if(save(v->{v.host.heard(from,now);return true;}))sendView(from,null);}else if(s.host.retired.contains(from))closed(from,party,"Your seat is no longer active.");}
                else if(type.equals("depart")){String token=PartyWire.text(body,"token",36);if(!PartyHost.uuid(token))return;boolean okay=save(v->{var h=v.host;int at=h.seat(from);if(at>0&&token.equals(h.acceptedTokens.get(from))){if(h.phase.equals("lobby"))return h.kick(from);h.end(h.seats.get(at).name+" left. This round has ended.");return true;}var invite=h.invitations.get(from);return invite!=null&&invite.token.equals(token)&&h.cancelInvite(from);});if(okay){broadcast();closed(from,party,"You left the party.");}else if(s.host.retired.contains(from)||s.host.phase.equals("ended"))closed(from,party,"This party is no longer active for your seat.");}
                return;
            }
            String expected=s.view!=null?s.view.host:s.joining!=null?s.joining.host:s.incoming!=null?s.incoming.host:null,current=s.view!=null?s.view.party:s.joining!=null?s.joining.party:s.incoming!=null?s.incoming.party:null;if(!from.equals(expected)||!party.equals(current))return;
            if(type.equals("closed")){String reason=PartyWire.text(body,"reason",160);save(v->{v.view=null;v.joining=null;v.incoming=null;v.pending=null;v.membershipToken="";v.status=reason;return true;});return;}
            if(!type.equals("state")||s.view==null&&s.joining==null)return;PartyView incoming=PartyWire.readView(body);if(!incoming.party.equals(party)||!incoming.host.equals(from)||!incoming.recipient.equals(s.self)||s.view!=null&&incoming.revision<s.view.revision)return;
            save(v->{if(v.view!=null&&incoming.revision<v.view.revision)return false;v.view=incoming;v.joining=null;v.lastHostAt=now;if(v.pending!=null&&incoming.ackSequence>=v.pending.sequence){v.status=incoming.ackId.equals(v.pending.id)?incoming.ackResult.equals("accepted")?"":incoming.ackResult.replace('_',' '):"Table synchronized; an old action was not repeated.";v.pending=null;}return true;});
        }catch(RuntimeException ignored){}
    }
}

