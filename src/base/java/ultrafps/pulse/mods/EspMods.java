/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.multiplayer.ClientLevel
 *  net.minecraft.client.multiplayer.ServerData
 *  net.minecraft.core.BlockPos
 *  net.minecraft.tags.BlockTags
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.monster.Enemy
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.level.block.Blocks
 *  net.minecraft.world.level.block.state.BlockState
 *  net.minecraft.world.level.chunk.LevelChunk
 *  net.minecraft.world.level.chunk.LevelChunkSection
 *  net.minecraft.world.level.chunk.status.ChunkStatus
 *  net.minecraft.world.phys.AABB
 *  net.minecraft.world.phys.Vec3
 */
package ultrafps.pulse.mods;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;
import ultrafps.pulse.gfx.Colors;
import ultrafps.pulse.gfx.Draw;
import ultrafps.pulse.gfx.Projector;

public final class EspMods {
    static EntityEsp entities;
    static BlockEsp blocks;
    private static long checkedAt;
    private static boolean cachedAllowed;
    private static final String NOTE = " Works in singleplayer and on servers you allow below. Most servers ban ESP, so only allow ones whose rules permit it.";

    private EspMods() {
    }

    public static void register() {
        entities = Pulse.add(new EntityEsp());
        blocks = Pulse.add(new BlockEsp());
    }

    public static boolean allowed(Minecraft minecraft) {
        long l = System.currentTimeMillis();
        if (l - checkedAt < 500L) {
            return cachedAllowed;
        }
        checkedAt = l;
        cachedAllowed = EspMods.computeAllowed(minecraft);
        return cachedAllowed;
    }

    private static boolean computeAllowed(Minecraft minecraft) {
        if (minecraft.hasSingleplayerServer() && minecraft.getSingleplayerServer() != null && !minecraft.getSingleplayerServer().isPublished()) {
            return true;
        }
        ServerData serverData = minecraft.getCurrentServer();
        return serverData != null && EspMods.servers().contains(EspMods.host(serverData.ip));
    }

    static List<String> servers() {
        String string = Pulse.EXTRA.get("espServers");
        if (string == null) {
            string = "142.79.47.120";
            Pulse.EXTRA.put("espServers", string);
        }
        ArrayList<String> arrayList = new ArrayList<String>();
        for (String string2 : string.split(",")) {
            if (string2.isBlank()) continue;
            arrayList.add(string2.trim());
        }
        return arrayList;
    }

    static void setServers(List<String> list) {
        checkedAt = 0L;
        Pulse.EXTRA.put("espServers", String.join((CharSequence)",", list));
        Pulse.markDirty();
    }

    static String host(String string) {
        String string2 = string.trim().toLowerCase(Locale.ROOT);
        int n = string2.lastIndexOf(58);
        if (n > 0 && string2.indexOf(58) == n) {
            string2 = string2.substring(0, n);
        }
        return string2;
    }

    static void addServerControls(Module module) {
        module.settings.add(new Setting.Action("allowServer", "Allow ESP on this server", "Adds the server you're on right now to the allow list.", () -> {
            ServerData serverData = Minecraft.getInstance().getCurrentServer();
            if (serverData == null) {
                return "JOIN A SERVER FIRST";
            }
            return EspMods.servers().contains(EspMods.host(serverData.ip)) ? "ALREADY ALLOWED" : "ALLOW " + EspMods.host(serverData.ip);
        }, () -> {
            String string;
            ServerData serverData = Minecraft.getInstance().getCurrentServer();
            if (serverData == null) {
                return;
            }
            List<String> list = EspMods.servers();
            if (!list.contains(string = EspMods.host(serverData.ip))) {
                list.add(string);
                EspMods.setServers(list);
                Pulse.toast("ESP allowed on " + string, true);
            }
        }));
        module.settings.add(new Setting.Listing("servers", "Servers where ESP is allowed", "X removes a server.", () -> {
            ArrayList<Setting.Listing.Entry> arrayList = new ArrayList<Setting.Listing.Entry>();
            for (String string : EspMods.servers()) {
                arrayList.add(new Setting.Listing.Entry(string, "", -1890790, true, () -> {}, () -> {
                    List<String> list = EspMods.servers();
                    list.remove(string);
                    EspMods.setServers(list);
                }));
            }
            return arrayList;
        }));
    }

    public static int glowColor(Entity entity) {
        if (entities == null || !entities.active() || EspMods.entities.mode.v == 1) {
            return 0;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (!EspMods.allowed(minecraft)) {
            return 0;
        }
        return entities.colorFor(minecraft, entity) & 0xFFFFFF;
    }

    static final class EntityEsp
    extends Module
    implements Pulse.Overlay {
        final Setting.Choice mode;
        final Setting.Bool players;
        final Setting.Bool hostile;
        final Setting.Bool passive;
        final Setting.Bool labels;
        final Setting.Color playerColor;
        final Setting.Color hostileColor;
        final Setting.Color passiveColor;
        final Setting.Num range;
        final Setting.Bool tracers;
        final Setting.Bool tracerPlayers;
        final Setting.Choice tracerFrom;
        final Setting.Choice tracerColor;
        final Setting.Num tracerWidth;
        final Setting.Num tracerOpacity;
        private long warnedAt;
        private final float[] tp = new float[3];
        private final float[] td = new float[2];

        EntityEsp() {
            super("entityesp", "Player & Mob ESP", "Outlines players and mobs so you can see them through walls, with optional tracer lines. Works in singleplayer and on servers you allow below. Most servers ban ESP, so only allow ones whose rules permit it.", Items.ENDER_EYE, false, -1, Module.Cat.PVP, Module.Cat.SURVIVAL);
            this.mode = this.choice("mode", "Style", "Glowing outline, a box drawn round them, or both.", 0, "Glow", "Box", "Glow + box");
            this.players = this.bool("players", "Players", "Show players.", true);
            this.hostile = this.bool("hostile", "Hostile mobs", "Show zombies, creepers, skeletons...", true);
            this.passive = this.bool("passive", "Other mobs", "Show animals and other mobs.", false);
            this.playerColor = this.color("playerColor", "Player colour", "Colour for players.", -11884289);
            this.hostileColor = this.color("hostileColor", "Hostile colour", "Colour for hostile mobs.", -1890790);
            this.passiveColor = this.color("passiveColor", "Other mob colour", "Colour for other mobs.", -10682518);
            this.labels = this.bool("labels", "Name + distance", "Show a name and distance above boxes.", true);
            this.range = this.num("range", "Range", "How far away to show things.", 64.0, 16.0, 256.0, 8.0, " blocks");
            this.tracers = this.bool("tracers", "Tracers", "Draw a line from your screen to each one, even when they're behind you.", true);
            this.tracerPlayers = this.bool("tracerPlayers", "Tracers: players only", "Only draw tracer lines to players, not mobs.", true);
            this.tracerFrom = this.choice("tracerFrom", "Tracers start from", "Where the lines start on your screen.", 0, "Crosshair", "Bottom", "Top");
            this.tracerColor = this.choice("tracerColor", "Tracer colour", "Use the ESP colour, or go red when close and green when far.", 1, "ESP colour", "By distance");
            this.tracerWidth = this.num("tracerWidth", "Tracer thickness", "Line thickness.", 1.0, 0.5, 3.0, 0.5, "px");
            this.tracerOpacity = this.num("tracerOpacity", "Tracer opacity", "How see-through the lines are.", 80.0, 20.0, 100.0, 5.0, "%");
            EspMods.addServerControls(this);
        }

        @Override
        protected void onEnable() {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level != null && !EspMods.allowed(minecraft)) {
                Pulse.toast("ESP is off here: allow this server in its settings", false);
            }
        }

        private void tracer(Draw draw, Minecraft minecraft, LivingEntity livingEntity, int n, float f, float f2, float f3) {
            float f4;
            float f5;
            float f6;
            float f7;
            boolean bl;
            float f8 = f2 / 2.0f;
            float f9 = this.tracerFrom.v == 0 ? f3 / 2.0f : (this.tracerFrom.v == 1 ? f3 - 1.0f : 1.0f);
            Vec3 vec3 = livingEntity.getPosition(f);
            double d = vec3.x;
            double d2 = vec3.y + (double)livingEntity.getBbHeight() * 0.5;
            double d3 = vec3.z;
            boolean bl2 = bl = Projector.project(d, d2, d3, this.tp) && this.tp[0] >= 0.0f && this.tp[0] <= f2 && this.tp[1] >= 0.0f && this.tp[1] <= f3;
            if (bl) {
                f7 = this.tp[0];
                f6 = this.tp[1];
            } else {
                if (!Projector.direction(d, d2, d3, this.td)) {
                    return;
                }
                float f10 = f2 / 2.0f;
                f5 = f3 / 2.0f;
                f4 = 3.0f;
                float f11 = Float.MAX_VALUE;
                if (this.td[0] > 1.0E-4f) {
                    f11 = Math.min(f11, (f2 - f4 - f10) / this.td[0]);
                }
                if (this.td[0] < -1.0E-4f) {
                    f11 = Math.min(f11, (f4 - f10) / this.td[0]);
                }
                if (this.td[1] > 1.0E-4f) {
                    f11 = Math.min(f11, (f3 - f4 - f5) / this.td[1]);
                }
                if (this.td[1] < -1.0E-4f) {
                    f11 = Math.min(f11, (f4 - f5) / this.td[1]);
                }
                if (f11 == Float.MAX_VALUE) {
                    return;
                }
                f7 = f10 + this.td[0] * f11;
                f6 = f5 + this.td[1] * f11;
            }
            int n2 = this.tracerColor.v == 1 ? ((f5 = (float)Math.min(1.0, Math.sqrt(livingEntity.distanceToSqr((Entity)minecraft.player)) / Math.max(8.0, this.range.v))) < 0.5f ? Colors.mix(-50646, -10166, f5 * 2.0f) : Colors.mix(-10166, -10682518, (f5 - 0.5f) * 2.0f)) : n | 0xFF000000;
            f5 = (float)(this.tracerOpacity.v / 100.0);
            f4 = (float)this.tracerWidth.v;
            draw.line(f8, f9, f7, f6, f4 + 1.0f, Colors.alpha(-16777216, f5 * 0.45f));
            draw.line(f8, f9, f7, f6, f4, Colors.alpha(n2, f5));
            if (!bl) {
                draw.fill(f7 - 1.5f, f6 - 1.5f, f7 + 1.5f, f6 + 1.5f, Colors.alpha(n2, f5));
            }
        }

        int colorFor(Minecraft minecraft, Entity entity) {
            if (entity == minecraft.player || !(entity instanceof LivingEntity) || !entity.isAlive()) {
                return 0;
            }
            if (minecraft.player != null && entity.distanceToSqr((Entity)minecraft.player) > this.range.v * this.range.v) {
                return 0;
            }
            if (entity instanceof Player) {
                return this.players.v ? this.playerColor.get() : 0;
            }
            if (entity instanceof Enemy) {
                return this.hostile.v ? this.hostileColor.get() : 0;
            }
            return this.passive.v ? this.passiveColor.get() : 0;
        }

        @Override
        public void overlay(Draw draw, Minecraft minecraft, float f, float f2) {
            boolean bl;
            boolean bl2 = bl = this.mode.v != 0;
            if (!bl && !this.tracers.v || minecraft.level == null || minecraft.player == null || minecraft.gui.hud.isHidden() || !EspMods.allowed(minecraft)) {
                return;
            }
            AABB aABB = minecraft.player.getBoundingBox().inflate(this.range.v);
            float[] fArray = new float[3];
            float f3 = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true);
            for (LivingEntity livingEntity2 : minecraft.level.getEntitiesOfClass(LivingEntity.class, aABB, livingEntity -> true)) {
                int n = this.colorFor(minecraft, (Entity)livingEntity2);
                if (n == 0) continue;
                if (this.tracers.v && (!this.tracerPlayers.v || livingEntity2 instanceof Player)) {
                    this.tracer(draw, minecraft, livingEntity2, n, f3, f, f2);
                }
                if (!bl) continue;
                AABB aABB2 = livingEntity2.getBoundingBox();
                float f4 = Float.MAX_VALUE;
                float f5 = Float.MAX_VALUE;
                float f6 = -3.4028235E38f;
                float f7 = -3.4028235E38f;
                int n2 = 0;
                for (int i = 0; i < 8; ++i) {
                    double d;
                    double d2 = (i & 1) == 0 ? aABB2.minX : aABB2.maxX;
                    double d3 = (i & 2) == 0 ? aABB2.minY : aABB2.maxY;
                    double d4 = d = (i & 4) == 0 ? aABB2.minZ : aABB2.maxZ;
                    if (!Projector.project(d2, d3, d, fArray)) continue;
                    ++n2;
                    f4 = Math.min(f4, fArray[0]);
                    f6 = Math.max(f6, fArray[0]);
                    f5 = Math.min(f5, fArray[1]);
                    f7 = Math.max(f7, fArray[1]);
                }
                if (n2 < 8) continue;
                draw.outline(f4 - 1.0f, f5 - 1.0f, f6 + 1.0f, f7 + 1.0f, 1.0f, -1879048192);
                draw.outline(f4, f5, f6, f7, 1.0f, n);
                if (!this.labels.v) continue;
                String string = livingEntity2.getName().getString() + "  " + Math.round(Math.sqrt(livingEntity2.distanceToSqr((Entity)minecraft.player))) + "m";
                draw.textCentered(string, (f4 + f6) / 2.0f, f5 - 10.0f, n, true);
            }
        }
    }

    static final class BlockEsp
    extends Module
    implements Pulse.Overlay {
        private final List<Kind> kinds = new ArrayList<Kind>();
        private final List<Setting.Bool> toggles = new ArrayList<Setting.Bool>();
        final Setting.Num range;
        final Setting.Num max;
        private List<Found> found = new ArrayList<Found>();
        private List<Found> building = new ArrayList<Found>();
        private int cursor;
        private int scanCx;
        private int scanCz;
        private int scanR;
        private ClientLevel lastLevel;
        private final IdentityHashMap<BlockState, Integer> memo = new IdentityHashMap();
        private int memoKey;

        BlockEsp() {
            super("blockesp", "Block ESP", "Highlights ores, chests and spawners through walls. Works in singleplayer and on servers you allow below. Most servers ban ESP, so only allow ones whose rules permit it.", Items.DIAMOND, false, -1, Module.Cat.SURVIVAL);
            this.kinds.add(new Kind("diamond", "Diamond ore", -11865857, blockState -> blockState.is(Blocks.DIAMOND_ORE) || blockState.is(Blocks.DEEPSLATE_DIAMOND_ORE)));
            this.kinds.add(new Kind("debris", "Ancient debris", -5214150, blockState -> blockState.is(Blocks.ANCIENT_DEBRIS)));
            this.kinds.add(new Kind("emerald", "Emerald ore", -12779670, blockState -> blockState.is(Blocks.EMERALD_ORE) || blockState.is(Blocks.DEEPSLATE_EMERALD_ORE)));
            this.kinds.add(new Kind("gold", "Gold ore", -10166, blockState -> blockState.is(BlockTags.GOLD_ORES)));
            this.kinds.add(new Kind("iron", "Iron ore", -2049888, blockState -> blockState.is(BlockTags.IRON_ORES)));
            this.kinds.add(new Kind("redstone", "Redstone ore", -50646, blockState -> blockState.is(Blocks.REDSTONE_ORE) || blockState.is(Blocks.DEEPSLATE_REDSTONE_ORE)));
            this.kinds.add(new Kind("lapis", "Lapis ore", -12952321, blockState -> blockState.is(Blocks.LAPIS_ORE) || blockState.is(Blocks.DEEPSLATE_LAPIS_ORE)));
            this.kinds.add(new Kind("chest", "Chests & barrels", -24512, blockState -> blockState.is(Blocks.CHEST) || blockState.is(Blocks.TRAPPED_CHEST) || blockState.is(Blocks.BARREL) || blockState.is(Blocks.ENDER_CHEST)));
            this.kinds.add(new Kind("shulker", "Shulker boxes", -3642369, blockState -> blockState.is(BlockTags.SHULKER_BOXES)));
            this.kinds.add(new Kind("spawner", "Spawners", -42296, blockState -> blockState.is(Blocks.SPAWNER) || blockState.is(Blocks.TRIAL_SPAWNER)));
            for (int i = 0; i < this.kinds.size(); ++i) {
                Kind kind = this.kinds.get(i);
                this.toggles.add(this.bool(kind.id, kind.name, "Highlight " + kind.name.toLowerCase(Locale.ROOT) + ".", i < 2 || kind.id.equals("chest") || kind.id.equals("spawner")));
            }
            this.range = this.num("range", "Range", "How far to look sideways (bigger = more work). Always covers the full height.", 48.0, 16.0, 96.0, 8.0, " blocks");
            this.max = this.num("max", "Max shown", "Most blocks to highlight at once.", 300.0, 50.0, 1000.0, 50.0, "");
            EspMods.addServerControls(this);
        }

        @Override
        protected void onEnable() {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level != null && !EspMods.allowed(minecraft)) {
                Pulse.toast("ESP is off here: allow this server in its settings", false);
            }
            this.memo.clear();
            this.found = new ArrayList<Found>();
            this.building = new ArrayList<Found>();
            this.cursor = 0;
        }

        private int kindOf(BlockState blockState) {
            Integer n = this.memo.get(blockState);
            if (n != null) {
                return n;
            }
            int n2 = -1;
            for (int i = 0; i < this.kinds.size(); ++i) {
                if (!this.toggles.get((int)i).v || !this.kinds.get((int)i).match.test(blockState)) continue;
                n2 = i;
                break;
            }
            this.memo.put(blockState, n2);
            return n2;
        }

        private int togglesKey() {
            int n = 1;
            for (Setting.Bool bool : this.toggles) {
                n = n * 31 + (bool.v ? 1 : 0);
            }
            return n;
        }

        private boolean wanted(BlockState blockState) {
            return this.kindOf(blockState) >= 0;
        }

        @Override
        public void tick(Minecraft minecraft) {
            ClientLevel clientLevel = minecraft.level;
            if (clientLevel == null || minecraft.player == null || !EspMods.allowed(minecraft)) {
                this.found.clear();
                return;
            }
            if (clientLevel != this.lastLevel) {
                this.lastLevel = clientLevel;
                this.memo.clear();
                this.cursor = 0;
                this.building.clear();
            }
            if (this.togglesKey() != this.memoKey) {
                this.memo.clear();
                this.memoKey = this.togglesKey();
            }
            if (this.cursor == 0) {
                this.scanCx = minecraft.player.getBlockX() >> 4;
                this.scanCz = minecraft.player.getBlockZ() >> 4;
                this.scanR = (this.range.i() >> 4) + 1;
            }
            int n = 2 * this.scanR + 1;
            int n2 = clientLevel.getSectionsCount();
            int n3 = n * n * n2;
            int n4 = 64;
            BlockPos blockPos = minecraft.player.blockPosition();
            double d = this.range.v * this.range.v;
            while (n4-- > 0 && this.cursor < n3) {
                LevelChunkSection levelChunkSection;
                int n5 = this.cursor / n2;
                int n6 = this.cursor % n2;
                ++this.cursor;
                int n7 = this.scanCx - this.scanR + n5 % n;
                int n8 = this.scanCz - this.scanR + n5 / n;
                LevelChunk levelChunk = clientLevel.getChunkSource().getChunk(n7, n8, ChunkStatus.FULL, false);
                if (levelChunk == null || (levelChunkSection = levelChunk.getSection(n6)) == null || levelChunkSection.hasOnlyAir() || !levelChunkSection.maybeHas(this::wanted)) continue;
                int n9 = clientLevel.getSectionYFromSectionIndex(n6) << 4;
                for (int i = 0; i < 16; ++i) {
                    for (int j = 0; j < 16; ++j) {
                        for (int k = 0; k < 16; ++k) {
                            double d2;
                            BlockState blockState = levelChunkSection.getBlockState(k, i, j);
                            int n10 = this.kindOf(blockState);
                            if (n10 < 0) continue;
                            int n11 = (n7 << 4) + k;
                            int n12 = n9 + i;
                            int n13 = (n8 << 4) + j;
                            double d3 = n11 - blockPos.getX();
                            if (d3 * d3 + (d2 = (double)(n13 - blockPos.getZ())) * d2 > d) continue;
                            this.building.add(new Found(n11, n12, n13, n10));
                        }
                    }
                }
            }
            if (this.cursor >= n3) {
                this.cursor = 0;
                this.building.sort((found, found2) -> Double.compare(BlockEsp.dist(found, blockPos), BlockEsp.dist(found2, blockPos)));
                if (this.building.size() > this.max.i()) {
                    this.building = new ArrayList<Found>(this.building.subList(0, this.max.i()));
                }
                this.found = this.building;
                this.building = new ArrayList<Found>();
            }
        }

        private static double dist(Found found, BlockPos blockPos) {
            double d = found.x - blockPos.getX();
            double d2 = found.y - blockPos.getY();
            double d3 = found.z - blockPos.getZ();
            return d * d + d2 * d2 + d3 * d3;
        }

        @Override
        public void overlay(Draw draw, Minecraft minecraft, float f, float f2) {
            if (minecraft.gui.hud.isHidden() || !EspMods.allowed(minecraft)) {
                return;
            }
            float[][] fArray = new float[8][3];
            for (Found found : this.found) {
                int[][] nArrayArray;
                int n;
                boolean bl = true;
                for (n = 0; n < 8 && bl; ++n) {
                    bl = Projector.project((double)found.x + ((n & 1) == 0 ? 0.02 : 0.98), (double)found.y + ((n & 2) == 0 ? 0.02 : 0.98), (double)found.z + ((n & 4) == 0 ? 0.02 : 0.98), fArray[n]);
                }
                if (!bl) continue;
                n = this.kinds.get((int)found.kind).color;
                for (int[] nArray : nArrayArray = new int[][]{{0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}}) {
                    draw.line(fArray[nArray[0]][0], fArray[nArray[0]][1], fArray[nArray[1]][0], fArray[nArray[1]][1], 1.0f, n);
                }
            }
        }

        record Kind(String id, String name, int color, Predicate<BlockState> match) {
        }

        record Found(int x, int y, int z, int kind) {
        }
    }
}

