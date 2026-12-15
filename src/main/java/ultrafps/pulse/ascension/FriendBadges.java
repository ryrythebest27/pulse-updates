package ultrafps.pulse.ascension;
import java.util.*;import com.google.gson.*;import net.minecraft.client.Minecraft;import ultrafps.pulse.phone.apps.PhonePeers;
/** Identity handshakes also work when friends join using different addresses for the same server. */
public final class FriendBadges {
    private static final PulseBadgeIndex index=new PulseBadgeIndex();private static final HashMap<String,Long> seen=new HashMap<>();private static long last;
    private FriendBadges(){}
    public static void tick(Minecraft mc){if(!PulseBadgeDiscovery.enabled()||mc.player==null||mc.getConnection()==null||!PhonePeers.available()){index.clear();seen.clear();return;}long now=System.currentTimeMillis();seen.entrySet().removeIf(e->now-e.getValue()>20000);if(now-last<8000)return;last=now;
        for(var friend:fr.zeffut.mcphone.client.net.Online.get().friends){boolean onServer=mc.getConnection().getOnlinePlayers().stream().anyMatch(p->p.getProfile().name().equalsIgnoreCase(friend.name()));if(onServer){JsonObject ping=new JsonObject();ping.addProperty("type","hello");PhonePeers.send(friend.number(),"badge",ping);}}
    }
    public static void receive(String from,JsonObject body){if(!PulseBadgeDiscovery.enabled())return;String type=body.get("type").getAsString();if(type.equals("hello")){JsonObject reply=new JsonObject();reply.addProperty("type","present");PhonePeers.send(from,"badge",reply);}if(type.equals("hello")||type.equals("present")){seen.put(from,System.currentTimeMillis());var claims=new ArrayList<PulseBadgeIndex.Identity>();for(var p:fr.zeffut.mcphone.client.net.Online.get().friends)if(seen.containsKey(p.number()))claims.add(new PulseBadgeIndex.Identity(p.uuid(),p.name(),true));index.update(claims,System.currentTimeMillis());}}
    public static boolean has(UUID id){Minecraft mc=Minecraft.getInstance();if(!PhonePeers.available()||mc.getConnection()==null)return false;var p=mc.getConnection().getPlayerInfo(id);return p!=null&&index.has(id,p.getProfile().name(),System.currentTimeMillis());}
}
