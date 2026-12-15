package ultrafps.pulse.combat;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;
import ultrafps.pulse.gfx.Draw;
import ultrafps.pulse.gfx.Projector;

/** Player-list removals create markers; leaving render distance alone never does. */
public final class Logouts extends Module implements Pulse.Overlay {
    public static Logouts instance;
    public final Setting.Num range = num("range", "Show distance", "Maximum distance for logout markers.", 128, 16, 512, 16, " blocks");
    public final Setting.Num lifetime = num("lifetime", "Keep markers", "Remove old markers after this many minutes. Returning players clear their marker automatically.", 30, 1, 120, 1, " minutes");
    public final Setting.Num width = num("width", "Line width", "Logout hitbox outline thickness.", 1.5, .5, 4, .5, "px");
    public final Setting.Bool labels = bool("labels", "Player labels", "Show the player's name, logout age and distance.", true);
    public final Setting.Color color = color("color", "Marker color", "Color of logout hitboxes and labels.", 0xFFFFAA55);
    private record Seen(String name, AABB box) {}
    private record Marker(Seen seen, long time) {}
    private final Map<UUID, Seen> seen = new LinkedHashMap<>();
    private final Map<UUID, Marker> markers = new LinkedHashMap<>();
    private ClientLevel owner;
    private ClientPacketListener connection;
    private final float[][] points = new float[8][3];
    private final boolean[] valid = new boolean[8];
    private final float[] label = new float[3];
    private static final int[][] EDGES = {{0,1},{2,3},{4,5},{6,7},{0,2},{1,3},{4,6},{5,7},{0,4},{1,5},{2,6},{3,7}};

    public Logouts() {
        super("logouts", "Logouts", "Show a hitbox at a player's last seen position when they disconnect. Only players observed while enabled can be marked. Markers show through walls and clear on rejoin, world change or disabling this module.", Items.OAK_DOOR, false, -1, Cat.SURVIVAL, Cat.PVP);
        action("clear", "Clear markers", "Remove all current logout markers.", () -> "Clear markers", markers::clear);
    }
    private void clear() { seen.clear(); markers.clear(); owner = null; connection = null; }
    @Override protected void onDisable() { clear(); }
    @Override public void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null || mc.getConnection() == null) { clear(); return; }
        if (owner != mc.level || connection != mc.getConnection()) {
            clear(); owner = mc.level; connection = mc.getConnection();
        }
        long now = System.currentTimeMillis();
        markers.entrySet().removeIf(e -> now - e.getValue().time >= lifetime.v * 60000
            || connection.getPlayerInfo(e.getKey()) != null);
        for (var player : mc.level.players()) {
            if (player == mc.player || player.isRemoved() || !player.isAlive()) continue;
            UUID id = player.getUUID();
            if (connection.getPlayerInfo(id) == null) continue;
            seen.remove(id);
            seen.put(id, new Seen(player.getName().getString(), player.getBoundingBox()));
            markers.remove(id);
        }
        trim(seen, 256);
    }
    public void removed(Minecraft mc, Collection<UUID> ids) {
        if (!active() || mc.level != owner || mc.getConnection() != connection || mc.player == null) return;
        for (UUID id : ids) {
            Seen last = seen.remove(id);
            if (last == null || id.equals(mc.player.getUUID())) continue;
            markers.remove(id);
            markers.put(id, new Marker(last, System.currentTimeMillis()));
        }
        trim(markers, 128);
    }
    private static void trim(Map<?, ?> map, int limit) {
        while (map.size() > limit) map.remove(map.keySet().iterator().next());
    }
    @Override public void overlay(Draw draw, Minecraft mc, float screenWidth, float screenHeight) {
        if (!active() || mc.player == null || mc.level != owner || mc.getConnection() != connection
            || mc.gui.screen() != null || mc.gui.hud.isHidden()) return;
        long now = System.currentTimeMillis();
        for (Marker marker : markers.values()) {
            if (now - marker.time >= lifetime.v * 60000) continue;
            AABB box = marker.seen.box;
            double distance = mc.player.getEyePosition().distanceTo(box.getCenter());
            if (distance > range.v) continue;
            int tint = color.get();
            for (int i = 0; i < 8; i++) valid[i] = Projector.project(
                (i & 1) == 0 ? box.minX : box.maxX, (i & 2) == 0 ? box.minY : box.maxY,
                (i & 4) == 0 ? box.minZ : box.maxZ, points[i]);
            for (int[] edge : EDGES) if (valid[edge[0]] && valid[edge[1]]) {
                float[] a = points[edge[0]], b = points[edge[1]];
                draw.line(a[0], a[1], b[0], b[1], (float) width.v, tint);
            }
            if (labels.v && Projector.project((box.minX + box.maxX) / 2, box.maxY + .25,
                (box.minZ + box.maxZ) / 2, label) && label[0] >= 0 && label[0] <= screenWidth
                && label[1] >= 12 && label[1] <= screenHeight) {
                long seconds = Math.max(0, (now - marker.time) / 1000);
                String age = seconds < 60 ? seconds + "s" : seconds / 60 + "m";
                draw.textCentered(marker.seen.name + " [Logout " + age + "] " + Math.round(distance) + "m",
                    label[0], label[1] - 10, tint, true);
            }
        }
    }
}
