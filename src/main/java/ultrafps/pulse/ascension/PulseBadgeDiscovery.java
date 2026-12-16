package ultrafps.pulse.ascension;

import java.util.*;
import com.google.gson.*;
import net.minecraft.client.Minecraft;
import fr.zeffut.mcphone.client.net.*;
import ultrafps.pulse.phone.PhoneHook;

/** Uses the phone relay's existing server-scoped discovery, with a distinct Pulse namespace. */
public final class PulseBadgeDiscovery {
    private static final PulseBadgeIndex index=new PulseBadgeIndex();
    private static String scope="";
    private static String cachedAddress,cachedRoom;
    private static long lastQuery;
    private static boolean requested;
    private PulseBadgeDiscovery(){}
    public static boolean enabled(){return EmeraldAscension.instance!=null&&EmeraldAscension.instance.badges.v;}
    public static String serverKey(Minecraft mc){
        return enabled()?scopeKey(mc):null;
    }
    /** Shared room identity, independent of the option that draws name badges. */
    public static String scopeKey(Minecraft mc){
        if(mc.player==null||mc.getCurrentServer()==null)return null;
        String address=mc.getCurrentServer().ip;
        if(mc.getConnection()!=null&&mc.getConnection().getConnection().getRemoteAddress() instanceof java.net.InetSocketAddress endpoint){
            String host=endpoint.getAddress()==null?endpoint.getHostString():endpoint.getAddress().getHostAddress();
            address=host+":"+endpoint.getPort();
        }
        if(!Objects.equals(address,cachedAddress)){cachedAddress=address;cachedRoom=PulseBadgeIndex.serverKey(address);}
        return cachedRoom;
    }
    public static void refresh(){lastQuery=0;}
    public static void reset(){scope="";lastQuery=0;requested=false;index.clear();}
    public static void tick(Minecraft mc){
        String room=serverKey(mc);
        if(room==null||!PhoneHook.installed()||!PhoneNet.online()){reset();return;}
        if(!room.equals(scope)){reset();scope=room;}
        long now=System.currentTimeMillis();if(now-lastQuery<5000)return;
        // Ensure our room has been announced before asking who else is in it.
        Presence.tick(mc);lastQuery=now;requested=true;PhoneNet.send(Map.of("t","nearby"));
    }
    public static void receive(JsonObject body){
        Minecraft mc=Minecraft.getInstance();String room=serverKey(mc);if(!requested||room==null||!room.equals(scope)||!PhoneNet.online())return;
        // The nearby API already restricts results to connected users whose nearby privacy
        // permits discovery. Its separate phone online-status flag is friends-only, even
        // for somebody visibly playing in our Minecraft roster.
        try{var claims=new ArrayList<PulseBadgeIndex.Identity>();for(var raw:body.getAsJsonArray("people")){if(claims.size()>=50)break;var p=raw.getAsJsonObject();claims.add(new PulseBadgeIndex.Identity(p.get("uuid").getAsString(),p.get("name").getAsString(),true));}index.update(claims,System.currentTimeMillis());}
        catch(RuntimeException ignored){index.clear();}
    }
    public static boolean has(UUID id){
        if(!enabled()||!PhoneHook.installed()||!PhoneNet.online())return false;
        Minecraft mc=Minecraft.getInstance();if(!Objects.equals(serverKey(mc),scope))return false;
        var info=mc.getConnection()==null?null:mc.getConnection().getPlayerInfo(id);
        return index.has(id,info==null?null:info.getProfile().name(),System.currentTimeMillis());
    }
    public static String status(){
        if(!EmeraldAscension.instance.badges.v)return "Pulse badges are off";
        if(!PhoneHook.installed())return "Phone addon missing • server badges still work";
        if(!PhoneNet.online())return "Phone relay: "+PhoneNet.status();
        if(serverKey(Minecraft.getInstance())==null)return "Join multiplayer to discover Pulse users";
        return "Connected • "+index.size(System.currentTimeMillis())+" other Pulse users nearby";
    }
}
