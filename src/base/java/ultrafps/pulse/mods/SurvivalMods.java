/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.platform.NativeImage
 *  com.mojang.blaze3d.systems.RenderSystem
 *  com.mojang.renderpearl.api.textures.FilterMode
 *  net.minecraft.ChatFormatting
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.GuiGraphicsExtractor
 *  net.minecraft.client.multiplayer.ClientLevel
 *  net.minecraft.client.player.LocalPlayer
 *  net.minecraft.client.renderer.texture.DynamicTexture
 *  net.minecraft.client.resources.sounds.SimpleSoundInstance
 *  net.minecraft.client.resources.sounds.SoundInstance
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.BlockPos$MutableBlockPos
 *  net.minecraft.network.chat.Component
 *  net.minecraft.network.chat.MutableComponent
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.world.entity.EquipmentSlot
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.level.BlockGetter
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.level.block.state.BlockState
 *  net.minecraft.world.level.levelgen.Heightmap$Types
 *  net.minecraft.world.level.material.MapColor
 *  net.minecraft.world.level.material.MapColor$Brightness
 *  org.joml.Matrix3x2fStack
 */
package ultrafps.pulse.mods;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import org.joml.Matrix3x2fStack;
import ultrafps.pulse.HudModule;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;
import ultrafps.pulse.gfx.Colors;
import ultrafps.pulse.gfx.Draw;
import ultrafps.pulse.gfx.Projector;

public final class SurvivalMods {
    static Minimap minimap;
    static Waypoints waypoints;
    static DeathWaypoints deathWaypoints;
    static DeathCoords deathCoords;
    static ShulkerPreview shulker;
    static InfiniteChat chat;
    static ChatTimestamps timestamps;
    private static long lastSend;
    static final int[] WP_COLORS;
    private static String lastDeathText;

    private SurvivalMods() {
    }

    public static void register() {
        minimap = Pulse.add(new Minimap());
        waypoints = Pulse.add(new Waypoints());
        deathWaypoints = Pulse.add(new DeathWaypoints());
        deathCoords = Pulse.add(new DeathCoords());
        shulker = Pulse.add(new ShulkerPreview());
        Pulse.add(new DurabilityWarnings());
        chat = Pulse.add(new InfiniteChat());
        timestamps = Pulse.add(new ChatTimestamps());
        Pulse.add(new ChatMacros());
    }

    public static void send(Minecraft minecraft, String string) {
        if (minecraft.player == null || minecraft.getConnection() == null || string == null) {
            return;
        }
        String string2 = string.trim();
        if (string2.isEmpty()) {
            return;
        }
        long l = System.currentTimeMillis();
        if (l - lastSend < 250L) {
            return;
        }
        lastSend = l;
        if (string2.startsWith("/")) {
            minecraft.getConnection().sendCommand(string2.substring(1));
        } else {
            minecraft.getConnection().sendChat(string2);
        }
    }

    static String dimName(Level level) {
        if (level == null) {
            return "overworld";
        }
        if (level.dimension() == Level.NETHER) {
            return "nether";
        }
        if (level.dimension() == Level.END) {
            return "end";
        }
        return level.dimension().identifier().getPath();
    }

    public static void onDeath(Minecraft minecraft) {
        LocalPlayer localPlayer = minecraft.player;
        if (localPlayer == null || deathCoords == null) {
            return;
        }
        BlockPos blockPos = localPlayer.blockPosition();
        String string = SurvivalMods.dimName((Level)minecraft.level);
        lastDeathText = "You died at " + blockPos.getX() + ", " + blockPos.getY() + ", " + blockPos.getZ() + " (" + string + ")";
        if (deathCoords.active()) {
            localPlayer.sendSystemMessage((Component)Component.literal((String)"[Pulse] ").withStyle(ChatFormatting.RED).append((Component)Component.literal((String)lastDeathText).withStyle(ChatFormatting.WHITE)));
        }
        if (deathWaypoints.active()) {
            String string2 = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT));
            SurvivalMods.waypoints.list.add(new Waypoint("Death " + string2, blockPos.getX(), blockPos.getY(), blockPos.getZ(), string, -54758, true));
            int n = 0;
            for (int i = SurvivalMods.waypoints.list.size() - 1; i >= 0; --i) {
                if (!SurvivalMods.waypoints.list.get((int)i).death || ++n <= SurvivalMods.deathWaypoints.keep.i()) continue;
                SurvivalMods.waypoints.list.remove(i);
            }
            Pulse.markDirty();
        }
    }

    public static String deathScreenText() {
        return deathCoords != null && deathCoords.active() ? lastDeathText : null;
    }

    public static boolean shulkerPreview() {
        return shulker != null && shulker.active();
    }

    public static boolean shulkerTint() {
        return shulker != null && SurvivalMods.shulker.tint.v;
    }

    public static int chatHistory(int n) {
        return chat != null && chat.active() ? SurvivalMods.chat.lines.i() : n;
    }

    public static Component stampChat(Component component) {
        if (timestamps == null || !timestamps.active() || component == null) {
            return component;
        }
        String string = LocalTime.now().format(DateTimeFormatter.ofPattern(SurvivalMods.timestamps.seconds.v ? "HH:mm:ss" : "HH:mm", Locale.ROOT));
        MutableComponent mutableComponent = Component.literal((String)("[" + string + "] ")).withStyle(ChatFormatting.DARK_GRAY);
        return mutableComponent.append(component);
    }

    static {
        WP_COLORS = new int[]{-1890790, -11884289, -10682518, -10166, -3642369, -30148, -11862048, -1};
    }

    static final class Minimap
    extends HudModule {
        static final int TEX = 256;
        final Setting.Num size;
        final Setting.Num range;
        final Setting.Bool rotate;
        final Setting.Bool players;
        final Setting.Bool showWaypoints;
        final Setting.Bool coords;
        private DynamicTexture tex;
        private final int[] storedX = new int[65536];
        private final int[] storedZ = new int[65536];
        private boolean dirtyTex;
        private int refresh;
        private ClientLevel lastLevel;

        Minimap() {
            super("minimap", "Minimap", "A live top-down map of the area around you with waypoints and (optionally) other players.", Items.FILLED_MAP, false, 1.0f, 0.0f, Module.Cat.SURVIVAL);
            this.size = this.num("size", "Map size", "How big the map is on screen.", 96.0, 48.0, 200.0, 4.0, "px");
            this.range = this.num("range", "Range", "How many blocks from you to the edge.", 48.0, 16.0, 120.0, 4.0, " blocks");
            this.rotate = this.bool("rotate", "Rotate with me", "The map turns so you're always facing up.", true);
            this.showWaypoints = this.bool("waypoints", "Show waypoints", "Waypoints as dots (stuck to the edge when far).", true);
            this.players = this.bool("players", "Show players", "Other players as dots. (Some servers don't allow this.)", false);
            this.coords = this.bool("coords", "Coordinates under map", "Your X Y Z under the map.", true);
            Arrays.fill(this.storedX, Integer.MIN_VALUE);
        }

        @Override
        protected void onDisable() {
            if (this.tex != null) {
                this.tex.close();
                this.tex = null;
            }
        }

        @Override
        public void tick(Minecraft minecraft) {
            int n;
            int n2;
            int n3;
            int n4;
            int n5;
            ClientLevel clientLevel = minecraft.level;
            if (clientLevel == null || minecraft.player == null) {
                return;
            }
            if (this.tex == null) {
                return;
            }
            if (clientLevel != this.lastLevel) {
                this.lastLevel = clientLevel;
                Arrays.fill(this.storedX, Integer.MIN_VALUE);
            }
            int n6 = minecraft.player.getBlockX();
            int n7 = minecraft.player.getBlockZ();
            int n8 = Math.min(127, this.range.i() + 24);
            NativeImage nativeImage = this.tex.getPixels();
            int n9 = 3500;
            boolean bl = clientLevel.dimensionType().hasCeiling();
            int n10 = minecraft.player.getBlockY();
            BlockPos.MutableBlockPos mutableBlockPos = new BlockPos.MutableBlockPos();
            for (n5 = -n8; n5 <= n8 && n9 > 0; ++n5) {
                for (n4 = -n8; n4 <= n8 && n9 > 0; ++n4) {
                    n3 = n7 + n5;
                    n2 = n6 + n4;
                    n = (n3 & 0xFF) * 256 + (n2 & 0xFF);
                    if (this.storedX[n] == n2 && this.storedZ[n] == n3) continue;
                    --n9;
                    nativeImage.setPixel(n2 & 0xFF, n3 & 0xFF, Minimap.column(clientLevel, mutableBlockPos, n2, n3, bl, n10));
                    this.storedX[n] = n2;
                    this.storedZ[n] = n3;
                    this.dirtyTex = true;
                }
            }
            n5 = 2 * n8 + 1;
            for (n4 = 0; n4 < 600; ++n4) {
                this.refresh = (this.refresh + 1) % (n5 * n5);
                n2 = n6 - n8 + this.refresh % n5;
                n3 = n7 - n8 + this.refresh / n5;
                nativeImage.setPixel(n2 & 0xFF, n3 & 0xFF, Minimap.column(clientLevel, mutableBlockPos, n2, n3, bl, n10));
                n = (n3 & 0xFF) * 256 + (n2 & 0xFF);
                this.storedX[n] = n2;
                this.storedZ[n] = n3;
            }
            this.dirtyTex = true;
        }

        private static int column(ClientLevel clientLevel, BlockPos.MutableBlockPos mutableBlockPos, int n, int n2, boolean bl, int n3) {
            BlockState blockState;
            MapColor mapColor;
            int n4;
            if (!clientLevel.hasChunk(n >> 4, n2 >> 4)) {
                return -15724526;
            }
            if (bl) {
                int n5 = Math.max(clientLevel.getMinY(), n3 - 40);
                for (n4 = Math.min(n3 + 2, clientLevel.getMaxY()); n4 > n5 && clientLevel.getBlockState((BlockPos)mutableBlockPos.set(n, n4, n2)).isAir(); --n4) {
                }
                if (n4 == Math.min(n3 + 2, clientLevel.getMaxY())) {
                    while (n4 > n5 && !clientLevel.getBlockState((BlockPos)mutableBlockPos.set(n, n4, n2)).isAir()) {
                        --n4;
                    }
                    while (n4 > n5 && clientLevel.getBlockState((BlockPos)mutableBlockPos.set(n, n4, n2)).isAir()) {
                        --n4;
                    }
                }
            } else {
                n4 = clientLevel.getHeight(Heightmap.Types.WORLD_SURFACE, n, n2) - 1;
            }
            if ((mapColor = (blockState = clientLevel.getBlockState((BlockPos)mutableBlockPos.set(n, n4, n2))).getMapColor((BlockGetter)clientLevel, (BlockPos)mutableBlockPos)) == MapColor.NONE) {
                return -15724526;
            }
            MapColor.Brightness brightness = MapColor.Brightness.NORMAL;
            if (!bl) {
                int n6 = clientLevel.getHeight(Heightmap.Types.WORLD_SURFACE, n, n2 - 1) - 1;
                brightness = n4 > n6 ? MapColor.Brightness.HIGH : (n4 < n6 ? MapColor.Brightness.LOW : MapColor.Brightness.NORMAL);
            }
            return mapColor.calculateARGBColor(brightness) | 0xFF000000;
        }

        @Override
        public void layout(Draw draw, Minecraft minecraft, boolean bl) {
            this.w = this.size.f();
            this.h = this.size.f() + (float)(this.coords.v ? 12 : 0);
        }

        @Override
        public void draw(Draw draw, Minecraft minecraft, boolean bl) {
            float f;
            float f2;
            float f3;
            float f4;
            float f5 = this.size.f();
            if (this.tex == null) {
                this.tex = new DynamicTexture(() -> "pulse_minimap", 256, 256, false);
                this.tex.getPixels().fillRect(0, 0, 256, 256, -15724526);
                this.tex.upload();
                this.dirtyTex = false;
            }
            if (this.dirtyTex) {
                this.tex.upload();
                this.dirtyTex = false;
            }
            draw.fill(-2.0f, -2.0f, f5 + 2.0f, f5 + 2.0f, -16053491);
            draw.fill(-1.0f, -1.0f, f5 + 1.0f, f5 + 1.0f, -1890790);
            LocalPlayer localPlayer = minecraft.player;
            double d = localPlayer == null ? 0.0 : localPlayer.getX();
            double d2 = localPlayer == null ? 0.0 : localPlayer.getZ();
            float f6 = localPlayer == null ? 0.0f : localPlayer.getYRot();
            float f7 = this.rotate.v ? 180.0f - f6 : 0.0f;
            float f8 = this.range.f();
            GuiGraphicsExtractor guiGraphicsExtractor = draw.g();
            int n = Math.round(draw.sx(0.0f));
            int n2 = Math.round(draw.sy(0.0f));
            int n3 = Math.round(draw.sx(f5));
            int n4 = Math.round(draw.sy(f5));
            guiGraphicsExtractor.enableScissor(n, n2, n3, n4);
            Matrix3x2fStack matrix3x2fStack = guiGraphicsExtractor.pose();
            matrix3x2fStack.pushMatrix();
            matrix3x2fStack.translate(draw.sx(f5 / 2.0f), draw.sy(f5 / 2.0f));
            matrix3x2fStack.rotate((float)Math.toRadians(f7));
            float f9 = (this.rotate.v ? 1.42f : 1.0f) * f5 / 2.0f * draw.scale();
            float f10 = this.rotate.v ? f8 * 1.42f : f8;
            int n5 = Math.round(f9);
            float f11 = (float)((d - (double)f10) / 256.0);
            float f12 = (float)((d + (double)f10) / 256.0);
            float f13 = (float)((d2 - (double)f10) / 256.0);
            float f14 = (float)((d2 + (double)f10) / 256.0);
            guiGraphicsExtractor.blit(this.tex.getTextureView(), RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST), -n5, -n5, n5, n5, f11, f12, f13, f14);
            matrix3x2fStack.popMatrix();
            guiGraphicsExtractor.disableScissor();
            float f15 = f5 / 2.0f;
            float f16 = f5 / 2.0f;
            float f17 = f5 / 2.0f / f8;
            double d3 = Math.toRadians(f7);
            float f18 = (float)Math.cos(d3);
            float f19 = (float)Math.sin(d3);
            if (this.showWaypoints.v && waypoints != null && minecraft.level != null) {
                String string = SurvivalMods.dimName((Level)minecraft.level);
                for (Waypoint waypoint : SurvivalMods.waypoints.list) {
                    if (!waypoint.shown || !waypoint.dim.equals(string)) continue;
                    f4 = (float)((double)waypoint.x + 0.5 - d) * f17;
                    f3 = (float)((double)waypoint.z + 0.5 - d2) * f17;
                    f2 = f4 * f18 - f3 * f19;
                    float f20 = f4 * f19 + f3 * f18;
                    f = f5 / 2.0f - 3.0f;
                    float f21 = Math.max(Math.abs(f2), Math.abs(f20));
                    if (f21 > f) {
                        f2 *= f / f21;
                        f20 *= f / f21;
                    }
                    draw.fillTop(f15 + f2 - 2.0f, f16 + f20 - 2.0f, f15 + f2 + 2.0f, f16 + f20 + 2.0f, -16777216);
                    draw.fillTop(f15 + f2 - 1.5f, f16 + f20 - 1.5f, f15 + f2 + 1.5f, f16 + f20 + 1.5f, waypoint.color);
                }
            }
            if (this.players.v && minecraft.level != null && localPlayer != null) {
                for (Player player : minecraft.level.players()) {
                    if (player == localPlayer) continue;
                    float f22 = (float)(player.getX() - d) * f17;
                    f4 = (float)(player.getZ() - d2) * f17;
                    f3 = f22 * f18 - f4 * f19;
                    f2 = f22 * f19 + f4 * f18;
                    if (Math.abs(f3) > f5 / 2.0f - 2.0f || Math.abs(f2) > f5 / 2.0f - 2.0f) continue;
                    draw.fillTop(f15 + f3 - 1.5f, f16 + f2 - 1.5f, f15 + f3 + 1.5f, f16 + f2 + 1.5f, -1);
                }
            }
            float f23 = this.rotate.v ? 0.0f : (float)Math.toRadians(f6 + 180.0f);
            float f24 = (float)Math.cos(f23);
            float f25 = (float)Math.sin(f23);
            float[][] fArrayArray = new float[][]{{0.0f, -5.0f}, {-3.5f, 4.0f}, {0.0f, 2.0f}, {3.5f, 4.0f}};
            float[] fArray = new float[4];
            float[] fArray2 = new float[4];
            for (int i = 0; i < 4; ++i) {
                fArray[i] = f15 + fArrayArray[i][0] * f24 - fArrayArray[i][1] * f25;
                fArray2[i] = f16 + fArrayArray[i][0] * f25 + fArrayArray[i][1] * f24;
            }
            draw.tri(fArray[0], fArray2[0], fArray[1], fArray2[1], fArray[2], fArray2[2], -1);
            draw.tri(fArray[0], fArray2[0], fArray[2], fArray2[2], fArray[3], fArray2[3], -2039584);
            float f26 = -f19 * (f5 / 2.0f - 5.0f);
            f = -f18 * (f5 / 2.0f - 5.0f);
            if (!this.rotate.v) {
                f26 = 0.0f;
                f = -(f5 / 2.0f - 5.0f);
            }
            draw.fill(f15 + f26 - 4.0f, f16 + f - 5.0f, f15 + f26 + 4.0f, f16 + f + 5.0f, -1342177280);
            draw.textCentered("N", f15 + f26, f16 + f - 4.0f, -42422, false);
            if (this.coords.v && localPlayer != null) {
                draw.textCentered(localPlayer.getBlockX() + ", " + localPlayer.getBlockY() + ", " + localPlayer.getBlockZ(), f5 / 2.0f, f5 + 4.0f, -1, true);
            }
        }
    }

    static final class Waypoints
    extends Module
    implements Pulse.Overlay,
    Pulse.Persistent {
        final List<Waypoint> list = new ArrayList<Waypoint>();
        final Setting.Num maxDistance;
        final Setting.Num labelScale;
        final Setting.Bool showDistance;
        final Setting.Bool beam;

        Waypoints() {
            super("waypoints", "Waypoints", "Save places and see them on screen (and on the minimap) with their distance.", Items.LODESTONE, false, 5, Module.Cat.SURVIVAL);
            this.action("add", "Add waypoint here", "Save your current position.", () -> "ADD HERE", () -> this.addHere(Minecraft.getInstance(), null));
            this.maxDistance = this.num("maxDistance", "Show within", "Hide waypoints farther than this.", 2000.0, 100.0, 20000.0, 100.0, " blocks");
            this.showDistance = this.bool("distance", "Show distance", "Distance under the name.", true);
            this.beam = this.bool("beam", "Light line", "A thin glowing line from the ground up at the waypoint.", true);
            this.labelScale = this.num("labelScale", "Label size", "Size of the on-screen labels.", 1.0, 0.5, 2.0, 0.1, "x");
            this.settings.add(new Setting.Listing("list", "Saved waypoints", "Click the lamp to show/hide, X to delete.", this::entries));
        }

        @Override
        public String keyLabel() {
            return "Add waypoint key";
        }

        @Override
        public void onKey(Minecraft minecraft) {
            if (this.enabled) {
                this.addHere(minecraft, null);
            }
        }

        void addHere(Minecraft minecraft, String string) {
            if (minecraft.player == null) {
                return;
            }
            BlockPos blockPos = minecraft.player.blockPosition();
            int n = 1;
            for (Waypoint waypoint : this.list) {
                if (waypoint.death) continue;
                ++n;
            }
            Waypoint waypoint = new Waypoint((String)(string != null ? string : "Waypoint " + n), blockPos.getX(), blockPos.getY(), blockPos.getZ(), SurvivalMods.dimName((Level)minecraft.level), WP_COLORS[(n - 1) % WP_COLORS.length], false);
            this.list.add(waypoint);
            Pulse.toast("Saved " + waypoint.name + " (" + waypoint.x + ", " + waypoint.y + ", " + waypoint.z + ")", true);
            Pulse.markDirty();
        }

        List<Setting.Listing.Entry> entries() {
            ArrayList<Setting.Listing.Entry> arrayList = new ArrayList<Setting.Listing.Entry>();
            for (Waypoint waypoint : new ArrayList<Waypoint>(this.list)) {
                arrayList.add(new Setting.Listing.Entry(waypoint.name, waypoint.x + ", " + waypoint.y + ", " + waypoint.z + "  " + waypoint.dim, waypoint.color, waypoint.shown, () -> {
                    waypoint.shown = !waypoint.shown;
                    Pulse.markDirty();
                }, () -> {
                    this.list.remove(waypoint);
                    Pulse.markDirty();
                }));
            }
            return arrayList;
        }

        @Override
        public void loadData() {
            String string;
            this.list.clear();
            for (int i = 0; i < 500 && (string = Pulse.EXTRA.get("wp." + i)) != null; ++i) {
                String[] stringArray = string.split("\\|", -1);
                if (stringArray.length < 8) continue;
                try {
                    Waypoint waypoint = new Waypoint(stringArray[0], Integer.parseInt(stringArray[1]), Integer.parseInt(stringArray[2]), Integer.parseInt(stringArray[3]), stringArray[4], (int)Long.parseLong(stringArray[5], 16), Boolean.parseBoolean(stringArray[7]));
                    waypoint.shown = Boolean.parseBoolean(stringArray[6]);
                    this.list.add(waypoint);
                    continue;
                }
                catch (NumberFormatException numberFormatException) {
                    // empty catch block
                }
            }
        }

        @Override
        public void saveData() {
            Pulse.EXTRA.keySet().removeIf(string -> string.startsWith("wp."));
            for (int i = 0; i < this.list.size(); ++i) {
                Waypoint waypoint = this.list.get(i);
                Pulse.EXTRA.put("wp." + i, waypoint.name.replace("|", "/") + "|" + waypoint.x + "|" + waypoint.y + "|" + waypoint.z + "|" + waypoint.dim + "|" + Integer.toHexString(waypoint.color) + "|" + waypoint.shown + "|" + waypoint.death);
            }
        }

        @Override
        public void overlay(Draw draw, Minecraft minecraft, float f, float f2) {
            this.draw(draw, minecraft, false);
        }

        void draw(Draw draw, Minecraft minecraft, boolean bl) {
            if (minecraft.player == null || minecraft.gui.hud.isHidden()) {
                return;
            }
            String string = SurvivalMods.dimName((Level)minecraft.level);
            float[] fArray = new float[3];
            for (Waypoint waypoint : this.list) {
                float[] fArray2;
                double d;
                double d2;
                double d3;
                if (!waypoint.shown || !waypoint.dim.equals(string) || bl && !waypoint.death || !Projector.project(d3 = (double)waypoint.x + 0.5, d2 = (double)waypoint.y + 1.0, d = (double)waypoint.z + 0.5, fArray) || (double)fArray[2] > this.maxDistance.v) continue;
                if (this.beam.v && Projector.project(d3, d2 + 60.0, d, fArray2 = new float[3])) {
                    draw.line(fArray[0], fArray[1], fArray2[0], fArray2[1], 1.0f, Colors.alpha(waypoint.color, 0.35f));
                }
                float f = this.labelScale.f();
                draw.origin(fArray[0], fArray[1], f);
                draw.tri(0.0f, -8.0f, -4.0f, -4.0f, 4.0f, -4.0f, waypoint.color);
                draw.tri(0.0f, 0.0f, -4.0f, -4.0f, 4.0f, -4.0f, Colors.mix(waypoint.color, -16777216, 0.35f));
                String string2 = Math.round(fArray[2]) + "m";
                int n = draw.width(waypoint.name);
                draw.fill((float)(-n) / 2.0f - 3.0f, -21.0f, (float)n / 2.0f + 3.0f, -10.0f, -1879048192);
                draw.text(waypoint.name, (float)(-n) / 2.0f, -19.0f, -1, false);
                if (this.showDistance.v) {
                    draw.textCentered(string2, 0.0f, 3.0f, -2236963, true);
                }
                draw.origin(0.0f, 0.0f, 1.0f);
            }
        }
    }

    static final class DeathWaypoints
    extends Module
    implements Pulse.Overlay {
        final Setting.Num keep = this.num("keep", "Keep last", "How many death waypoints to keep.", 3.0, 1.0, 10.0, 1.0, "");

        @Override
        public void overlay(Draw draw, Minecraft minecraft, float f, float f2) {
            if (waypoints != null && !waypoints.active()) {
                waypoints.draw(draw, minecraft, true);
            }
        }

        DeathWaypoints() {
            super("deathwaypoints", "Death Waypoints", "Automatically saves a red waypoint where you die so you can get your stuff back.", Items.SKELETON_SKULL, true, -1, Module.Cat.SURVIVAL);
        }
    }

    static final class DeathCoords
    extends Module {
        DeathCoords() {
            super("deathcoords", "Death Coordinates", "Shows exactly where you died on the death screen and in chat.", Items.RECOVERY_COMPASS, true, -1, Module.Cat.SURVIVAL);
        }
    }

    static final class ShulkerPreview
    extends Module {
        final Setting.Bool tint = this.bool("tint", "Box colour", "Tint the preview with the shulker box's colour.", true);

        ShulkerPreview() {
            super("shulkerpreview", "Shulker Box Preview", "Hover a shulker box to see what's inside as a grid.", Items.SHULKER_BOX, true, -1, Module.Cat.SURVIVAL);
        }
    }

    static final class DurabilityWarnings
    extends HudModule {
        final Setting.Num percent;
        final Setting.Bool sound;
        private final List<String> warnings = new ArrayList<String>();
        private final Set<String> warned = new HashSet<String>();

        DurabilityWarnings() {
            super("durabilitywarn", "Durability Warnings", "Flashing warning (and a ping) when armour or tools are about to break.", Items.ANVIL, true, 0.5f, 0.3f, Module.Cat.SURVIVAL, Module.Cat.PVP);
            this.percent = this.num("percent", "Warn below", "Warn when durability left is below this.", 10.0, 1.0, 50.0, 1.0, "%");
            this.sound = this.bool("sound", "Ping sound", "Play a sound when an item first gets low.", true);
        }

        @Override
        public void tick(Minecraft minecraft) {
            this.warnings.clear();
            if (minecraft.player == null) {
                return;
            }
            this.check(minecraft, minecraft.player.getMainHandItem(), "Held item");
            this.check(minecraft, minecraft.player.getOffhandItem(), "Offhand");
            String[] stringArray = new String[]{"Helmet", "Chestplate", "Leggings", "Boots"};
            EquipmentSlot[] equipmentSlotArray = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (int i = 0; i < 4; ++i) {
                this.check(minecraft, minecraft.player.getItemBySlot(equipmentSlotArray[i]), stringArray[i]);
            }
        }

        private void check(Minecraft minecraft, ItemStack itemStack, String string) {
            if (!itemStack.isDamageableItem()) {
                return;
            }
            int n = itemStack.getMaxDamage() - itemStack.getDamageValue();
            String string2 = string + ":" + String.valueOf(itemStack.getItem());
            if ((double)(n * 100) <= this.percent.v * (double)itemStack.getMaxDamage()) {
                this.warnings.add(string + " - " + n + " left!");
                if (this.warned.add(string2) && this.sound.v) {
                    minecraft.getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)((SoundEvent)SoundEvents.NOTE_BLOCK_PLING.value()), (float)0.6f, (float)0.8f));
                }
            } else {
                this.warned.remove(string2);
            }
        }

        @Override
        public boolean shouldShow(Minecraft minecraft, boolean bl) {
            return !this.warnings.isEmpty();
        }

        @Override
        public void layout(Draw draw, Minecraft minecraft, boolean bl) {
            float f = draw.width("Boots - 12 left!");
            for (String string : this.warnings) {
                f = Math.max(f, (float)draw.width(string));
            }
            this.w = f + 20.0f;
            this.h = Math.max(1, bl && this.warnings.isEmpty() ? 1 : this.warnings.size()) * 12 + 2;
        }

        @Override
        public void draw(Draw draw, Minecraft minecraft, boolean bl) {
            boolean bl2 = System.currentTimeMillis() / 400L % 2L == 0L;
            List<String> list = bl && this.warnings.isEmpty() ? List.of("Boots - 12 left!") : this.warnings;
            for (int i = 0; i < list.size(); ++i) {
                float f = i * 12;
                draw.fill(0.0f, f, this.w, f + 11.0f, bl2 ? -1606418432 : -1608515584);
                draw.fill(3.0f, f + 3.0f, 8.0f, f + 8.0f, bl2 ? -50402 : -8775152);
                draw.text(list.get(i), 12.0f, f + 2.0f, bl2 ? -7976 : -30086, true);
            }
        }
    }

    static final class InfiniteChat
    extends Module {
        final Setting.Num lines = this.num("lines", "History", "How many chat lines to keep.", 2000.0, 100.0, 20000.0, 100.0, " lines");

        InfiniteChat() {
            super("infinitechat", "Infinite Chat Scroll", "Keep way more chat history so you can scroll back further.", Items.WRITABLE_BOOK, true, -1, Module.Cat.SURVIVAL);
        }
    }

    static final class ChatTimestamps
    extends Module {
        final Setting.Bool seconds = this.bool("seconds", "Seconds", "Include seconds.", false);

        ChatTimestamps() {
            super("chattimestamps", "Chat Timestamps", "Adds the time before each chat message.", Items.CLOCK, false, -1, Module.Cat.SURVIVAL);
        }
    }

    static final class ChatMacros
    extends Module {
        final Setting.Key[] keys = new Setting.Key[8];
        final Setting.Text[] texts = new Setting.Text[8];

        ChatMacros() {
            super("chatmacros", "Chat Macros (AutoText)", "Press a key to send a message or command, like G for \"gg\" or H for /home.", Items.PAPER, false, -1, Module.Cat.SURVIVAL, Module.Cat.PVP);
            String[] stringArray = new String[]{"gg", "/home", "", "", "", "", "", ""};
            int[] nArray = new int[]{10, -1, -1, -1, -1, -1, -1, -1};
            for (int i = 0; i < 8; ++i) {
                this.keys[i] = this.keySetting("key" + i, "Macro " + (i + 1) + " key", "Key that sends macro " + (i + 1) + ".", nArray[i]);
                this.texts[i] = this.text("text" + i, "Macro " + (i + 1) + " message", "Text to send (start with / for a command).", stringArray[i], 256);
            }
        }

        @Override
        public boolean usesKey() {
            return false;
        }

        @Override
        public void onAnyKey(Minecraft minecraft, int n) {
            for (int i = 0; i < 8; ++i) {
                if (this.keys[i].v != n || n == -1 || this.texts[i].v.isBlank()) continue;
                SurvivalMods.send(minecraft, this.texts[i].v);
                return;
            }
        }
    }

    public static final class Waypoint {
        String name;
        int x;
        int y;
        int z;
        String dim;
        int color;
        boolean shown = true;
        boolean death;

        Waypoint(String string, int n, int n2, int n3, String string2, int n4, boolean bl) {
            this.name = string;
            this.x = n;
            this.y = n2;
            this.z = n3;
            this.dim = string2;
            this.color = n4;
            this.death = bl;
        }
    }
}

