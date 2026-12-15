package ultrafps.pulse.combat;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.phys.Vec3;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;
import ultrafps.pulse.gfx.Draw;
import ultrafps.pulse.gfx.Projector;

public final class StashFinder extends Module implements Pulse.Overlay {
    public final Setting.Num range = num("range", "Search distance", "Notify about storage within this 3D distance. Searches only chunks already loaded by the server.", 64, 16, 128, 8, " blocks");
    public final Setting.Num minimum = num("minimum", "Minimum chest blocks", "Nearby chest blocks needed for an alert. A double chest counts as two blocks. Set to 1 to find lone chests. Natural chests may also trigger alerts.", 3, 1, 32, 1, "");
    public final Setting.Bool barrels = bool("barrels", "Include barrels", "Count barrels as storage alongside regular and trapped chests.", false);
    public final Setting.Bool shulkers = bool("shulkers", "Include shulker boxes", "Count placed shulker boxes as storage.", false);
    public final Setting.Num cooldown = num("cooldown", "Repeat delay", "Wait this long before another notification about the same storage blocks.", 300, 30, 1800, 30, " sec");
    public final Setting.Bool sound = bool("sound", "Notification sound", "Play a short tone when a possible stash is found.", true);
    public final Setting.Bool chat = bool("chat", "Keep coordinates in local chat", "Add the location to your own chat history. Sends no chat message to the server.", true);
    public final Setting.Bool markers = bool("markers", "Show stash markers", "Show a small marker with storage count and distance through walls.", true);
    private static final int MAX_STORAGE = 4096;
    private static final int CLUSTER_DISTANCE = 8;
    private ClientLevel owner;
    private final Set<BlockPos> building = new LinkedHashSet<>();
    private final Map<BlockPos, Long> announced = new HashMap<>();
    private List<Cluster> found = List.of();
    private int cursor, scanX, scanZ, scanRadius;
    private long nextAlert;
    private final float[] point = new float[3];

    public StashFinder() {
        super("stashfinder", "Stash Finder", "Notifies you about nearby chest clusters, with coordinates and optional sound. Labels possible stashes: normal server data cannot prove who placed a chest. Default: 3 chest blocks within 64 blocks.", Items.CHEST, false, -1, Cat.SURVIVAL);
    }

    public boolean wanted(BlockState state) {
        return state.is(Blocks.CHEST) || state.is(Blocks.TRAPPED_CHEST)
            || (barrels.v && state.is(Blocks.BARREL)) || (shulkers.v && state.is(BlockTags.SHULKER_BOXES));
    }

    @Override public void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) { reset(); return; }
        if (owner != mc.level) { reset(); owner = mc.level; }
        if (cursor == 0) {
            scanX = mc.player.getBlockX() >> 4;
            scanZ = mc.player.getBlockZ() >> 4;
            scanRadius = (int) Math.ceil(range.v / 16) + 1;
            building.clear();
        }
        int diameter = scanRadius * 2 + 1;
        int total = diameter * diameter;
        Vec3 player = mc.player.position();
        for (int budget = 0; budget < 4 && cursor < total; budget++, cursor++) {
            int cx = scanX - scanRadius + cursor % diameter;
            int cz = scanZ - scanRadius + cursor / diameter;
            LevelChunk chunk = mc.level.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false);
            if (chunk == null) continue;
            for (BlockEntity entity : chunk.getBlockEntities().values()) {
                BlockPos pos = entity.getBlockPos();
                if (!entity.isRemoved() && wanted(entity.getBlockState()) && near(player, pos, range.v)) building.add(pos.immutable());
                if (building.size() >= MAX_STORAGE) break;
            }
            if (building.size() >= MAX_STORAGE) { cursor = total; break; }
        }
        if (cursor >= total) {
            // Recheck after the incremental scan so broken chests and chunks unloaded mid-scan disappear.
            building.removeIf(pos -> !near(player, pos, range.v) || !mc.level.hasChunkAt(pos) || !wanted(mc.level.getBlockState(pos)));
            found = clusters(building, player, minimum.i());
            cursor = 0;
        }
        if (mc.gui.screen() == null) notifyNearby(mc);
    }

    private void notifyNearby(Minecraft mc) {
        long now = System.currentTimeMillis();
        if (now < nextAlert) return;
        long oldest = now - (long) (cooldown.v * 1000);
        announced.entrySet().removeIf(entry -> entry.getValue() < oldest);
        for (Cluster cluster : found) {
            BlockPos pos = cluster.anchor();
            if (cluster.members().size() < minimum.i() || !near(mc.player.position(), pos, range.v)
                || !mc.level.hasChunkAt(pos) || !wanted(mc.level.getBlockState(pos))
                || cluster.members().stream().anyMatch(announced::containsKey)) continue;
            int distance = (int) Math.round(mc.player.position().distanceTo(Vec3.atCenterOf(pos)));
            String text = "Possible stash: " + cluster.members().size() + " storage blocks, " + distance + "m, at "
                + pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
            Pulse.toast("Possible stash: " + cluster.members().size() + " storage blocks (" + distance + "m)", true);
            if (chat.v) mc.gui.hud.getChat().addClientSystemMessage(Component.literal("[Pulse] " + text));
            if (sound.v) mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING.value(), 1.2f, 0.65f));
            for (BlockPos member : cluster.members()) announced.put(member, now);
            // Bound memory even while moving rapidly through large storage areas.
            if (announced.size() > MAX_STORAGE * 2) {
                announced.entrySet().stream().sorted(Map.Entry.comparingByValue()).limit(announced.size() - MAX_STORAGE)
                    .map(Map.Entry::getKey).toList().forEach(announced::remove);
            }
            nextAlert = now + 2500;
            break;
        }
    }

    public static boolean near(Vec3 player, BlockPos pos, double distance) {
        return player.distanceToSqr(Vec3.atCenterOf(pos)) <= distance * distance;
    }

    /** Spatial buckets keep clustering bounded in dense storage areas. */
    public static List<Cluster> clusters(Set<BlockPos> positions, Vec3 player, int minimum) {
        Map<BlockPos, List<BlockPos>> buckets = new HashMap<>();
        for (BlockPos pos : positions) buckets.computeIfAbsent(bucket(pos), key -> new ArrayList<>()).add(pos);
        Set<BlockPos> visited = new HashSet<>();
        List<Cluster> result = new ArrayList<>();
        for (BlockPos seed : positions) {
            if (!visited.add(seed)) continue;
            List<BlockPos> members = new ArrayList<>();
            ArrayDeque<BlockPos> queue = new ArrayDeque<>();
            queue.add(seed);
            while (!queue.isEmpty()) {
                BlockPos current = queue.removeFirst();
                members.add(current);
                BlockPos cell = bucket(current);
                for (int x=-1; x<=1; x++) for (int y=-1; y<=1; y++) for (int z=-1; z<=1; z++) {
                    for (BlockPos candidate : buckets.getOrDefault(cell.offset(x,y,z), List.of())) {
                        if (!visited.contains(candidate) && current.distSqr(candidate) <= CLUSTER_DISTANCE * CLUSTER_DISTANCE) {
                            visited.add(candidate);
                            queue.addLast(candidate);
                        }
                    }
                }
            }
            if (members.size() >= minimum) {
                BlockPos anchor = members.stream().min(Comparator.comparingDouble(pos -> player.distanceToSqr(Vec3.atCenterOf(pos)))).orElseThrow();
                result.add(new Cluster(List.copyOf(members), anchor));
            }
        }
        result.sort(Comparator.comparingDouble(cluster -> player.distanceToSqr(Vec3.atCenterOf(cluster.anchor()))));
        return List.copyOf(result);
    }

    private static BlockPos bucket(BlockPos pos) {
        return new BlockPos(Math.floorDiv(pos.getX(), CLUSTER_DISTANCE), Math.floorDiv(pos.getY(), CLUSTER_DISTANCE), Math.floorDiv(pos.getZ(), CLUSTER_DISTANCE));
    }

    @Override public void overlay(Draw draw, Minecraft mc, float width, float height) {
        if (!markers.v || owner != mc.level || mc.player == null || mc.gui.screen() != null) return;
        int shown = 0;
        for (Cluster cluster : found) {
            if (cluster.members().size() < minimum.i() || !near(mc.player.position(), cluster.anchor(), range.v)) continue;
            Vec3 pos = Vec3.atCenterOf(cluster.anchor()).add(0, 1, 0);
            if (!Projector.project(pos.x, pos.y, pos.z, point) || point[0] < 8 || point[0] > width - 8 || point[1] < 18 || point[1] > height - 10) continue;
            float x = point[0], y = point[1];
            int color = 0xFFFFD27D;
            draw.line(x, y-4, x+4, y, 1.5f, color);
            draw.line(x+4, y, x, y+4, 1.5f, color);
            draw.line(x, y+4, x-4, y, 1.5f, color);
            draw.line(x-4, y, x, y-4, 1.5f, color);
            String text = cluster.members().size() + " storage | " + Math.round(mc.player.position().distanceTo(pos)) + "m";
            draw.textCentered(text, x, y-16, color, true);
            if (++shown >= 8) break;
        }
    }

    @Override protected void onDisable() { reset(); }
    private void reset() { owner = null; cursor = 0; building.clear(); announced.clear(); found = List.of(); nextAlert = 0; }
    public record Cluster(List<BlockPos> members, BlockPos anchor) {}
}
