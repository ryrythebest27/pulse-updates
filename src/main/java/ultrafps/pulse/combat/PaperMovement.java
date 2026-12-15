package ultrafps.pulse.combat;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;

/** Bounded, positionless updates for Paper's movement allowance; one actual position per tick. */
public final class PaperMovement {
    private PaperMovement() {}
    public static boolean active(Minecraft mc) {
        if (mc.getSingleplayerServer() != null || mc.player == null || mc.player.connection == null) return false;
        String brand = mc.player.connection.serverBrand();
        if (brand == null) return false;
        brand = brand.toLowerCase(Locale.ROOT);
        return brand.contains("paper") || brand.contains("purpur") || brand.contains("folia") || brand.contains("pufferfish");
    }
    public static double limit(double distance) { return Math.min(distance, 180); }
    public static int updates(double distance) { return Math.clamp((int)Math.ceil(distance / 9) - 1, 0, 19); }
    public static void prepare(LocalPlayer player, double distance) {
        if (!active(Minecraft.getInstance())) return;
        for (int i = 0; i < updates(distance); i++)
            // The following vanilla position update flushes this small batch together.
            player.connection.getConnection().send(new ServerboundMovePlayerPacket.StatusOnly(player.onGround(), player.horizontalCollision), null, false);
    }
}
