package ultrafps.pulse.phone.spotify;

import com.google.gson.JsonObject;
import java.util.*;
import fr.zeffut.mcphone.client.net.Online;
import fr.zeffut.mcphone.client.ui.PhoneOS;
import ultrafps.pulse.phone.apps.PhoneGameStore;
import ultrafps.pulse.phone.apps.PhonePeers;

/** Real Spotify share links over the existing mutual-contact relay. No Spotify APIs/audio. */
public final class SpotifyContacts {
    private static long lastTick;
    private static String identity="";
    private static final LinkedHashMap<String,Long> sent=new LinkedHashMap<>(),received=new LinkedHashMap<>();
    public static String status="";
    private SpotifyContacts(){}
    public static SpotifyState state(){return PhoneGameStore.get().spotify;}
    private static boolean save(java.util.function.Function<SpotifyState,Boolean> action){return Boolean.TRUE.equals(PhoneGameStore.transaction(s->action.apply(s.spotify)));}
    public static boolean allowed(String number){
        if(!PhoneGameStore.get().networkEnabled||!SpotifyState.number(number))return false;
        var friend=PhonePeers.friend(number);return friend!=null&&!Online.get().isBlocked(friend.uuid())&&!PhoneGameStore.get().socialBlocked.contains(friend.uuid().toLowerCase(Locale.ROOT));
    }
    private static boolean bind(){
        if(!PhonePeers.available())return false;String me=PhonePeers.me();if(!SpotifyState.number(me))return false;
        if(!me.equals(identity)){identity=me;sent.clear();received.clear();lastTick=0;}
        return state().self.equals(me)||save(s->{s.bind(me);return true;});
    }
    private static void remember(LinkedHashMap<String,Long> map,String key,long now){map.put(key,now);while(map.size()>64)map.remove(map.keySet().iterator().next());}
    private static boolean recent(Map<String,Long> map,String key,long now,long delay){Long previous=map.get(key);return previous!=null&&now>=previous&&now-previous<delay;}
    public static boolean useLink(String pasted){
        try{String link=SpotifyLinks.invite(pasted);if(PhonePeers.available()&&!bind())return false;boolean ok=save(s->{s.jamLink=link;s.linkSetAt=System.currentTimeMillis();return true;});status=ok?"Link saved. Choose a contact to invite.":"The link could not be saved.";return ok;}
        catch(RuntimeException invalid){status="Paste Spotify's copied Jam link, not a song or sign-in link.";return false;}
    }
    public static boolean clearLink(){boolean ok=save(s->{s.jamLink="";s.linkSetAt=0;return true;});if(ok)status="Local link cleared. End the real Jam in Spotify.";return ok;}
    public static boolean invite(String number){
        if(!bind()||!allowed(number)||!Online.get().isOnline(number)){status="Choose an online mutual phone contact.";return false;}
        long now=System.currentTimeMillis();if(recent(sent,number,now,5000)){status="Wait a few seconds before sending another invite.";return false;}
        String url=state().jamLink;if(!SpotifyLinks.valid(url)){status="First save the Jam link copied from Spotify.";return false;}
        var invite=new SpotifyState.Invite(UUID.randomUUID().toString(),PhonePeers.me(),number,url,now);
        if(!save(s->{s.prune(now);if(s.outgoing.size()>=SpotifyState.CAP)return false;s.outgoing.add(invite);return true;})){status="Clear old invitations or check your save before sending.";return false;}
        remember(sent,number,now);transmit(invite,now);status="Invitation queued. Spotify confirms whether the Jam is still active.";return true;
    }
    private static void transmit(SpotifyState.Invite invite,long now){
        if(!allowed(invite.to)||!Online.get().isOnline(invite.to)||!invite.active(now)||invite.attempts>=6)return;
        String id=invite.id;var body=SpotifyWire.invite(invite);
        if(!save(s->{var current=s.findOutgoing(id);if(current==null||!current.status.equals("pending"))return false;current.attempts++;current.lastAttempt=now;return true;}))return;
        PhonePeers.send(invite.to,"spotify",body);
    }
    public static boolean retry(String id){if(!bind())return false;var invite=state().findOutgoing(id);long now=System.currentTimeMillis();if(invite==null||!allowed(invite.to)||!invite.active(now)||!invite.status.equals("pending")||recent(sent,invite.to,now,5000))return false;if(!save(s->{var i=s.findOutgoing(id);if(i==null)return false;i.attempts=0;i.lastAttempt=0;return true;}))return false;remember(sent,invite.to,now);transmit(state().findOutgoing(id),now);return true;}
    public static boolean clearOutgoing(String id){return save(s->s.outgoing.removeIf(i->i.id.equals(id)));}
    public static boolean dismiss(String id){
        var invite=state().findIncoming(id);if(invite==null)return false;String from=invite.from;boolean ok=save(s->s.incoming.removeIf(i->i.id.equals(id)));if(ok&&allowed(from))PhonePeers.send(from,"spotify",SpotifyWire.message("dismissed",id));return ok;
    }
    public static boolean open(String id){
        if(!bind())return false;var invite=state().findIncoming(id);if(invite==null||!invite.to.equals(PhonePeers.me())||!allowed(invite.from)||!invite.active(System.currentTimeMillis())){status="This invitation expired or the contact is unavailable.";return false;}
        if(!SpotifyLauncher.openInvite(invite.url)){status="Spotify could not be opened. Copy the link and open it yourself.";return false;}
        boolean recorded=save(s->{var i=s.findIncoming(id);if(i==null)return false;i.status="opened";return true;});
        if(recorded)PhonePeers.send(invite.from,"spotify",SpotifyWire.message("opened",id));status="Sent to your browser. Finish joining in the Spotify app.";return true;
    }
    public static String copyable(String id){if(!bind())return "";var i=state().findIncoming(id);return i!=null&&i.to.equals(PhonePeers.me())&&allowed(i.from)&&i.active(System.currentTimeMillis())?i.url:"";}
    public static void receive(String from,JsonObject body){
        if(!allowed(from)||!bind())return;try{
            var packet=SpotifyWire.parse(body);long now=System.currentTimeMillis();
            if(recent(received,from,now,1000))return;remember(received,from,now);
            if(packet.type().equals("invite")){
                var invite=packet.invite();if(!invite.from.equals(from)||!invite.to.equals(PhonePeers.me())||!invite.active(now)||invite.created>now+300000)return;
                String key=from+":"+invite.id;boolean duplicate=state().seen.contains(key);
                if(duplicate){PhonePeers.send(from,"spotify",SpotifyWire.message(state().findIncoming(invite.id)!=null&&state().findIncoming(invite.id).status.equals("opened")?"opened":"received",invite.id));return;}
                if(!save(s->s.accept(invite,from,PhonePeers.me(),now)))return;
                PhonePeers.send(from,"spotify",SpotifyWire.message("received",invite.id));
                var friend=PhonePeers.friend(from);PhoneOS.get().notify("pulse_spotify","Spotify Jam invitation",(friend==null?"A contact":friend.name())+" shared a Spotify link. Open Spotify to join.",()->PhoneOS.get().open("pulse_spotify"));
            }else save(s->s.acknowledge(packet.id(),from,packet.type(),now));
        }catch(RuntimeException invalid){/* Reject without logging private invitation links. */}
    }
    public static void tick(){
        long now=System.currentTimeMillis();if(now>=lastTick&&now-lastTick<2000)return;lastTick=now;
        if(!PhoneGameStore.get().networkEnabled||!bind())return;
        var s=state();boolean needs=s.incoming.stream().anyMatch(i->!i.active(now)||!allowed(i.from))||s.outgoing.stream().anyMatch(i->!i.active(now)||!allowed(i.to))||s.linkSetAt>0&&(now<s.linkSetAt-300000||now-s.linkSetAt>=24*60*60_000L);
        if(needs)save(v->{v.prune(now);v.incoming.removeIf(i->!allowed(i.from));v.outgoing.removeIf(i->!allowed(i.to));return true;});
        for(var invite:List.copyOf(state().outgoing))if(invite.status.equals("pending")&&invite.attempts<6&&(invite.lastAttempt==0||now<invite.lastAttempt||now-invite.lastAttempt>=5000)){transmit(invite,now);break;}
    }
}
