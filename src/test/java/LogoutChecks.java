import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.phys.AABB;
import ultrafps.pulse.combat.Logouts;
import static org.mockito.Mockito.*;

public class LogoutChecks {
    private static int checks;
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        checks++; System.out.println("PASS " + message);
    }
    private static Map<?, ?> map(Logouts module, String name) throws Exception {
        Field field = Logouts.class.getDeclaredField(name); field.setAccessible(true);
        return (Map<?, ?>) field.get(module);
    }
    public static void main(String[] args) throws Exception {
        SharedConstants.tryDetectVersion(); Bootstrap.bootStrap();
        Minecraft mc = mock(Minecraft.class);
        mc.player = mock(LocalPlayer.class); mc.level = mock(ClientLevel.class);
        UUID self = UUID.randomUUID(), other = UUID.randomUUID();
        when(mc.player.getUUID()).thenReturn(self);
        ClientPacketListener connection = mock(ClientPacketListener.class);
        when(mc.getConnection()).thenReturn(connection);
        RemotePlayer player = mock(RemotePlayer.class);
        when(player.getUUID()).thenReturn(other); when(player.isAlive()).thenReturn(true);
        when(player.getName()).thenReturn(Component.literal("ExamplePlayer"));
        AABB box = new AABB(10, 64, 20, 10.6, 65.8, 20.6);
        when(player.getBoundingBox()).thenReturn(box);
        PlayerInfo info = mock(PlayerInfo.class);
        when(connection.getPlayerInfo(other)).thenReturn(info);
        when(mc.level.players()).thenReturn((List) List.of(mc.player, player));
        Logouts module = new Logouts(); module.enabled = true;
        module.tick(mc);
        check(map(module, "seen").size() == 1, "Only remote players are tracked");
        when(mc.level.players()).thenReturn(List.of()); module.tick(mc);
        check(map(module, "markers").isEmpty(), "Leaving render distance does not create a logout");
        when(connection.getPlayerInfo(other)).thenReturn(null);
        module.removed(mc, List.of(other));
        check(map(module, "markers").size() == 1, "Player-list removal records a last seen logout hitbox");
        Object marker = map(module, "markers").get(other);
        var seenMethod = marker.getClass().getDeclaredMethod("seen"); seenMethod.setAccessible(true);
        Object seen = seenMethod.invoke(marker);
        var boxMethod = seen.getClass().getDeclaredMethod("box"); boxMethod.setAccessible(true);
        check(boxMethod.invoke(seen).equals(box), "The stored marker preserves the actual player bounding box");
        when(mc.level.players()).thenReturn((List) List.of(player)); module.tick(mc);
        check(map(module, "markers").size() == 1, "A lingering disconnected entity does not erase its marker");
        module.removed(mc, List.of(UUID.randomUUID(), self));
        check(map(module, "markers").size() == 1, "Unknown players and self do not create false markers");
        when(connection.getPlayerInfo(other)).thenReturn(info);
        when(mc.level.players()).thenReturn(List.of()); module.tick(mc);
        check(map(module, "markers").isEmpty(), "Rejoining clears the marker even before the entity loads");
        when(mc.level.players()).thenReturn((List) List.of(player)); module.tick(mc);
        module.enabled = false; module.removed(mc, List.of(other));
        check(map(module, "markers").isEmpty(), "Disabled module ignores logout packets");
        module.enabled = true; when(connection.getPlayerInfo(other)).thenReturn(null);
        module.removed(mc, List.of(other));
        mc.level = mock(ClientLevel.class); module.tick(mc);
        check(map(module, "markers").isEmpty() && map(module, "seen").isEmpty(), "Changing dimension clears markers and snapshots");
        mc.level = null; module.tick(mc);
        check(map(module, "markers").isEmpty(), "Disconnecting from the world is safe");
        System.out.println("ALL " + checks + " LOGOUT CHECKS PASSED");
    }
}
