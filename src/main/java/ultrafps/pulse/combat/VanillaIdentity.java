package ultrafps.pulse.combat;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.BrandPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.KnownPack;
import net.minecraft.world.item.Items;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;

/** Independently implemented identity filtering. No downloads, tokens, telemetry or account access. */
public final class VanillaIdentity extends Module {
    public static VanillaIdentity instance;
    public VanillaIdentity() {
        super("vanillaidentity", "Vanilla Identity", "On remote servers, reports vanilla as the client brand, suppresses mod channel announcements/payloads, and hides non-Minecraft known packs. Singleplayer keeps its required local handshakes. Enable before joining; reconnect after changes. Modded servers needing custom channels may not work. Does not hide module behavior or every possible client fingerprint.", Items.GRASS_BLOCK, true, -1, Cat.SURVIVAL);
    }
    public static boolean enabledNow() { return instance != null && instance.active(); }
    private static boolean filteringNow() {
        Minecraft mc = Minecraft.getInstance();
        // The integrated server runs Fabric too. Filtering its configuration
        // replies leaves required tasks (including attachment negotiation) pending.
        return enabledNow() && (mc == null || mc.getSingleplayerServer() == null);
    }
    public static String brand(String original) { return filteringNow() ? "vanilla" : original; }
    public static boolean allows(Identifier id) {
        // Vanilla 26.3 sends only its brand through the serverbound custom-payload codec.
        // Normal movement, chat, item use, resource packs and configuration use other packet types.
        return id.equals(BrandPayload.TYPE.id());
    }
    public static Packet<?> outgoing(Packet<?> packet) {
        if (!filteringNow()) return packet;
        if(packet instanceof ServerboundCustomPayloadPacket custom && ultrafps.pulse.ascension.EmeraldAscension.instance!=null && (ultrafps.pulse.ascension.EmeraldAscension.instance.badges.v || ultrafps.pulse.chess.ChessClient.instance!=null)){
            String id=custom.payload().type().id().toString();
            if(id.startsWith("voicechat:")&&net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("voicechat"))return packet;
            if(id.equals("pulse:presence")||id.equals("minecraft:register")||id.equals("minecraft:unregister"))return packet;
        }
        if (!(packet instanceof ServerboundCustomPayloadPacket custom)) return packet;
        return allows(custom.payload().type().id()) ? new ServerboundCustomPayloadPacket(new BrandPayload("vanilla")) : null;
    }
    public static List<KnownPack> packs(List<KnownPack> packs) {
        return filteringNow() ? packs.stream().filter(p -> "minecraft".equals(p.namespace())).toList() : packs;
    }
    private void changed() {
        if (Minecraft.getInstance().getConnection() != null) Pulse.toast("Vanilla Identity: reconnect to apply", true);
    }
    @Override protected void onEnable() { changed(); }
    @Override protected void onDisable() { changed(); }
}
