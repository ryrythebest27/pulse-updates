package ultrafps.pulse.ascension;

import java.util.*;
import com.google.gson.*;
import net.minecraft.client.Minecraft;
import fr.zeffut.mcphone.client.net.Online;
import ultrafps.pulse.phone.apps.PhonePeers;

/** Pulse-specific mutual-friend handshakes, scoped to people actually in our roster. */
public final class FriendBadges {
    private static final PulseBadgeIndex index=new PulseBadgeIndex();
    private static final HashMap<String,Long> seen=new HashMap<>();
    private static long last;
    private FriendBadges(){}
    public static void reset(){index.clear();seen.clear();last=0;}
    private static boolean ready(Minecraft mc){return PulseBadgeDiscovery.enabled()&&mc.player!=null&&mc.getConnection()!=null&&PhonePeers.available();}
    private static boolean onServer(Minecraft mc,Online.Person friend){
        return mc.getConnection().getOnlinePlayers().stream().anyMatch(p->
            PulseBadgeIndex.samePlayer(friend.uuid(),friend.name(),p.getProfile().id(),p.getProfile().name()));
    }
    private static void refresh(Minecraft mc,long now){
        seen.entrySet().removeIf(e->now-e.getValue()>=PulseBadgeIndex.TTL||now<e.getValue());
        var claims=new ArrayList<PulseBadgeIndex.Identity>();
        for(var friend:Online.get().friends)if(seen.containsKey(friend.number()))
            claims.add(new PulseBadgeIndex.Identity(friend.uuid(),friend.name(),true));
        index.update(claims,now);
    }
    public static void tick(Minecraft mc){
        if(!ready(mc)){reset();return;}
        long now=System.currentTimeMillis();refresh(mc,now);
        if(now>=last&&now-last<8000)return;last=now;
        for(var friend:Online.get().friends)if(onServer(mc,friend)){
            JsonObject ping=new JsonObject();ping.addProperty("type","hello");
            // Repeated pings must not pile up behind actual game/call messages.
            PhonePeers.sendLatest(friend.number(),"badge",ping);
        }
    }
    public static void receive(String from,JsonObject body){
        Minecraft mc=Minecraft.getInstance();if(!ready(mc)||body==null)return;
        Online.Person friend=PhonePeers.friend(from);
        if(friend==null||!onServer(mc,friend)||!body.has("type")||!body.get("type").isJsonPrimitive()||!body.getAsJsonPrimitive("type").isString())return;
        String type=body.get("type").getAsString();if(!type.equals("hello")&&!type.equals("present"))return;
        if(type.equals("hello")){JsonObject reply=new JsonObject();reply.addProperty("type","present");PhonePeers.sendLatest(from,"badge",reply);}
        long now=System.currentTimeMillis();seen.put(from,now);refresh(mc,now);
    }
    public static boolean has(UUID id){
        Minecraft mc=Minecraft.getInstance();if(!ready(mc))return false;
        var p=mc.getConnection().getPlayerInfo(id);if(p==null)return false;
        return index.has(id,p.getProfile().name(),System.currentTimeMillis());
    }
}
