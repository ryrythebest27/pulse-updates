package ultrafps.pulse.cosmetics;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import ultrafps.pulse.phone.PhoneHook;
import ultrafps.pulse.phone.apps.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Real player/world render state plus bounded UUID-bound contact and same-server appearances. */
public final class CosmeticsClient {
    private record Remote(CosmeticsLook look,long at){}
    public record PetDraw(UUID owner,String item,double px,double py,double pz,double x,double y,double z,double yaw,double walking,boolean animate){}
    private static final ConcurrentHashMap<String,Remote> remote=new ConcurrentHashMap<>();
    private static final HashMap<UUID,CosmeticFollower> followers=new HashMap<>();
    private static volatile Map<UUID,CosmeticsLook> visible=Map.of();
    private static volatile List<PetDraw> pets=List.of();
    private static volatile boolean animations=true;
    private static Object world;
    private static long lastBroadcast,lastTick;
    private static int localHash;
    private static int broadcastCursor;
    private static volatile String sharingStatus="Open a world to wear your cosmetics.";
    private CosmeticsClient(){}
    public static CosmeticsLook look(UUID player){return visible.getOrDefault(player,CosmeticsLook.EMPTY);}
    public static List<PetDraw> pets(){return pets;}
    public static boolean animate(){return animations;}
    public static String sharingStatus(){return sharingStatus;}
    public static void changed(){lastBroadcast=0;}
    public static void clear(){remote.clear();followers.clear();visible=Map.of();pets=List.of();world=null;lastTick=lastBroadcast=0;broadcastCursor=0;CosmeticRender.lastQuads=0;sharingStatus="Open a world to wear your cosmetics.";}
    public static void receive(String from,JsonObject body){
        if(PhonePeers.friend(from)==null)return;
        try{CosmeticsLook look=CosmeticsLook.read(body);long now=System.currentTimeMillis();Remote prior=remote.get(from);if(prior!=null&&now-prior.at<1000)return;if(remote.size()>=32&&!remote.containsKey(from))return;remote.put(from,new Remote(look,now));}catch(RuntimeException ignored){}
    }
    public static void tick(Minecraft mc){
        if(!PhoneHook.installed()||mc.level==null||mc.player==null){clear();return;}
        if(world!=mc.level){clear();world=mc.level;}
        var state=PhoneGameStore.get().cosmetics;long now=System.currentTimeMillis();double dt=lastTick==0?.05:Math.clamp((now-lastTick)/1000.0,0,.2);lastTick=now;
        animations=state.animations;HashMap<UUID,CosmeticsLook> looks=new HashMap<>();CosmeticsLook own=state.look();if(state.showOwn)looks.put(mc.player.getUUID(),own);
        boolean online=PhonePeers.available();remote.entrySet().removeIf(e->!online||now-e.getValue().at>45000||PhonePeers.friend(e.getKey())==null);
        if(online&&state.showFriends){
            for(var entry:remote.entrySet()){
                var friend=PhonePeers.friend(entry.getKey());if(friend==null)continue;
                for(var player:mc.level.players())if(!player.getUUID().equals(mc.player.getUUID())&&ultrafps.pulse.ascension.PulseBadgeIndex.samePlayer(friend.uuid(),friend.name(),player.getUUID(),player.getName().getString())){looks.put(player.getUUID(),entry.getValue().look);break;}
            }
        }
        if(state.showFriends&&ultrafps.pulse.social.PulseSocial.ready()){
            for(var person:ultrafps.pulse.social.PulseSocial.people()){
                if(ultrafps.pulse.social.PulseSocial.isBlocked(person.uuid()))continue;
                for(var player:mc.level.players())if(!player.getUUID().equals(mc.player.getUUID())&&
                    ultrafps.pulse.ascension.PulseBadgeIndex.samePlayer(person.uuid().toString(),person.name(),player.getUUID(),player.getName().getString())){
                    looks.put(player.getUUID(),person.look());break;
                }
            }
        }
        visible=Map.copyOf(looks);
        ArrayList<PetDraw> nextPets=new ArrayList<>();Set<UUID> present=new HashSet<>();
        if(state.showPets)for(AbstractClientPlayer player:mc.level.players()){
            CosmeticsLook look=looks.get(player.getUUID());if(look==null||look.pet().isEmpty()||player.isInvisible()||player.isSpectator()||player.distanceToSqr(mc.player)>48*48||nextPets.size()>=32)continue;
            UUID id=player.getUUID();present.add(id);double angle=Math.toRadians(player.getYRot()),side=id.equals(mc.player.getUUID())?state.petSide:1;
            double tx=player.getX()+Math.sin(angle)*.75-Math.cos(angle)*.7*side,tz=player.getZ()-Math.cos(angle)*.75-Math.sin(angle)*.7*side,ty=player.getY()+.03;
            var follower=followers.computeIfAbsent(id,k->new CosmeticFollower());follower.advance(tx,ty,tz,dt);
            nextPets.add(new PetDraw(id,look.pet(),follower.previousX,follower.previousY,follower.previousZ,follower.x,follower.y,follower.z,Math.toRadians(180-player.getYRot()),Math.min(1,player.getDeltaMovement().horizontalDistance()*6),state.animations));
        }
        followers.keySet().retainAll(present);pets=List.copyOf(nextPets);
        CosmeticsLook shared=state.sharedLook();int hash=shared.hashCode();if(hash!=localHash){lastBroadcast=0;localHash=hash;}
        sharingStatus=!state.sharing()?"Sharing off · only your client renders your look":ultrafps.pulse.social.PulseSocial.ready()?"Sharing with Pulse players on this server":online?"Sharing with phone friends · server sync offline":"Saved locally · connect to share with other Pulse players";
        if(online&&now-lastBroadcast>=8000){lastBroadcast=now;
            var candidates=fr.zeffut.mcphone.client.net.Online.get().friends.stream().filter(friend->mc.level.players().stream().anyMatch(p->ultrafps.pulse.ascension.PulseBadgeIndex.samePlayer(friend.uuid(),friend.name(),p.getUUID(),p.getName().getString()))).limit(32).toList();
            if(!candidates.isEmpty()){for(int i=0;i<Math.min(16,candidates.size());i++){var friend=candidates.get((broadcastCursor+i)%candidates.size());PhonePeers.sendLatest(friend.number(),"cosmetics",shared.packet());}broadcastCursor=(broadcastCursor+Math.min(16,candidates.size()))%candidates.size();}
        }
    }
}
