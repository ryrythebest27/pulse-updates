package ultrafps.pulse.ascension;
import java.util.*;import com.google.gson.*;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;import net.fabricmc.fabric.api.client.networking.v1.*;
import net.minecraft.network.RegistryFriendlyByteBuf;import net.minecraft.network.codec.StreamCodec;import net.minecraft.network.protocol.common.custom.CustomPacketPayload;import net.minecraft.resources.Identifier;import net.minecraft.client.Minecraft;import net.minecraft.network.chat.Component;
public final class PulsePresence {
 public static final Identifier CHANNEL=Identifier.fromNamespaceAndPath("pulse","presence");public static boolean connected;private static boolean hello;private static long last;public static final Set<UUID> peers=new HashSet<>();public static final List<String> industry=new ArrayList<>(),flight=new ArrayList<>();
 public record Payload(String json)implements CustomPacketPayload{
  public static final Type<Payload> TYPE=new Type<>(CHANNEL);
  public static final StreamCodec<RegistryFriendlyByteBuf,Payload> CODEC=StreamCodec.of((b,p)->b.writeUtf(p.json,32767),b->new Payload(b.readUtf(32767)));
  public Type<? extends CustomPacketPayload> type(){return TYPE;}
 }
 public static void register(){PayloadTypeRegistry.serverboundPlay().register(Payload.TYPE,Payload.CODEC);PayloadTypeRegistry.clientboundPlay().register(Payload.TYPE,Payload.CODEC);ClientPlayNetworking.registerGlobalReceiver(Payload.TYPE,(payload,context)->context.client().execute(()->receive(payload.json)));
 ClientPlayConnectionEvents.JOIN.register((handler,sender,mc)->{connected=false;hello=false;last=0;peers.clear();industry.clear();flight.clear();PulseBadgeDiscovery.reset();});ClientPlayConnectionEvents.DISCONNECT.register((handler,mc)->{connected=false;peers.clear();industry.clear();flight.clear();PulseBadgeDiscovery.reset();});}
 public static void tick(Minecraft mc){PulseBadgeDiscovery.tick(mc);if(mc.player==null||!EmeraldAscension.instance.badges.v||!ClientPlayNetworking.canSend(Payload.TYPE)||System.currentTimeMillis()-last<15000)return;last=System.currentTimeMillis();JsonObject msg=new JsonObject();msg.addProperty("protocol",1);msg.addProperty("op",hello?"save":"hello");if(hello){EmeraldAscension.save();msg.add("state",AscensionStore.JSON.toJsonTree(EmeraldAscension.state));}ClientPlayNetworking.send(new Payload(msg.toString()));hello=true;}
 private static void receive(String json){try{JsonObject message=JsonParser.parseString(json).getAsJsonObject();if(message.get("protocol").getAsInt()!=1)return;if(message.has("chess")){ultrafps.pulse.chess.ChessClient.receive(message.getAsJsonObject("chess"));return;}if(!EmeraldAscension.instance.badges.v)return;connected=true;peers.clear();for(JsonElement id:message.getAsJsonArray("peers"))peers.add(UUID.fromString(id.getAsString()));industry.clear();flight.clear();for(JsonElement row:message.getAsJsonArray("industry"))industry.add(row.getAsString());for(JsonElement row:message.getAsJsonArray("flight"))flight.add(row.getAsString());if(message.has("state")&&!EmeraldAscension.persistenceBlocked){AscensionState remote=GroveSaveCode.decode(message.get("state").toString());if(remote.savedAt>EmeraldAscension.state.savedAt+15000||EmeraldAscension.freshAccount){EmeraldAscension.bind(remote,true);EmeraldAscension.save();EmeraldAscension.status="Newer account save restored from server";}}EmeraldAscension.freshAccount=false;}catch(Exception e){ultrafps.pulse.Pulse.LOG.warn("Pulse companion response rejected",e);}}
 public static boolean has(UUID id){Minecraft mc=Minecraft.getInstance();return EmeraldAscension.instance!=null&&EmeraldAscension.instance.badges.v&&(peers.contains(id)||mc.player!=null&&mc.player.getUUID().equals(id)||PulseBadgeDiscovery.has(id)||FriendBadges.has(id));}
 public static boolean tab(UUID id){return has(id);}
 public static boolean name(UUID id){return has(id);}
 public static Component badge(Component original){
  Component logo=Component.literal("\uE001").withStyle(style->style.withFont(new net.minecraft.network.chat.FontDescription.AtlasSprite(net.minecraft.data.AtlasIds.GUI,Identifier.fromNamespaceAndPath("pulse","badge"))).withColor(0xffffff));
  return Component.empty().append(logo).append(Component.literal(" ")).append(original.copy());
 }
}



