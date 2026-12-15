/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.Options
 *  net.minecraft.client.multiplayer.PlayerInfo
 *  net.minecraft.client.multiplayer.ServerData
 *  net.minecraft.core.BlockPos
 *  net.minecraft.network.chat.Component
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.level.Level
 */
package ultrafps.pulse.mods;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import ultrafps.pulse.HudModule;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;
import ultrafps.pulse.TextHud;
import ultrafps.pulse.Track;
import ultrafps.pulse.gfx.Colors;
import ultrafps.pulse.gfx.Draw;

public final class InfoHuds {
    private InfoHuds() {
    }

    public static void register() {
        Pulse.add(new Fps());
        Pulse.add(new Cps());
        Pulse.add(new Keystrokes());
        Pulse.add(new Ping());
        Pulse.add(new Tps());
        Pulse.add(new Coords());
        Pulse.add(new Compass());
        Pulse.add(new Speed());
        Pulse.add(new Clock());
        Pulse.add(new Stopwatch());
        Pulse.add(new DayCounter());
        Pulse.add(new Playtime());
        Pulse.add(new ServerAddress());
        Pulse.add(new Biome());
        Pulse.add(new ChunkCoords());
        Pulse.add(new Memory());
    }

    static String facingText(Minecraft minecraft) {
        if (minecraft.player == null) {
            return "South (+Z)";
        }
        float f = (minecraft.player.getYRot() % 360.0f + 360.0f) % 360.0f;
        int n = Math.round(f / 45.0f) & 7;
        return switch (n) {
            case 0 -> "South (+Z)";
            case 1 -> "South-West";
            case 2 -> "West (-X)";
            case 3 -> "North-West";
            case 4 -> "North (-Z)";
            case 5 -> "North-East";
            case 6 -> "East (+X)";
            default -> "South-East";
        };
    }

    static final class Fps
    extends TextHud {
        final Setting.Bool shine = this.bool("shine", "Shine at 1000+", "The number turns emerald at 1000+ fps and diamond at 2000+.", true);

        Fps() {
            super("fps", "FPS Counter", "Shows your frames per second. Glows emerald above 1000 and diamond above 2000.", Items.REDSTONE, true, 0.0f, 0.0f, Module.Cat.HUD);
        }

        @Override
        protected String text(Minecraft minecraft, boolean bl) {
            return minecraft.getFps() + " FPS";
        }

        @Override
        protected int color(Minecraft minecraft) {
            if (!this.shine.v) {
                return this.textColor.get();
            }
            int n = minecraft.getFps();
            if (n < 1000) {
                return this.textColor.get();
            }
            int n2 = n >= 2000 ? -4589825 : -8585330;
            float f = 0.5f + 0.5f * (float)Math.sin((double)System.currentTimeMillis() / 220.0);
            return Colors.mix(n2, -1, (float)Math.round(f * 4.0f) / 4.0f * 0.45f);
        }
    }

    static final class Cps
    extends TextHud {
        final Setting.Choice mode = this.choice("mode", "Show", "Which buttons to count.", 0, "Left | Right", "Left only", "Right only");

        Cps() {
            super("cps", "CPS Counter", "Clicks per second for left and right mouse buttons.", Items.STONE_PRESSURE_PLATE, false, 0.0f, 0.06f, Module.Cat.HUD, Module.Cat.PVP);
        }

        @Override
        protected String text(Minecraft minecraft, boolean bl) {
            return switch (this.mode.v) {
                case 1 -> Track.cpsLeft() + " CPS";
                case 2 -> Track.cpsRight() + " CPS";
                default -> Track.cpsLeft() + " | " + Track.cpsRight() + " CPS";
            };
        }
    }

    static final class Keystrokes
    extends HudModule {
        final Setting.Bool mouse;
        final Setting.Bool space;
        final Setting.Bool showCps;
        final Setting.Color pressed;
        final Setting.Color idle;
        final Setting.Color text;
        private final float[] anim = new float[7];
        private long last;

        Keystrokes() {
            super("keystrokes", "Keystrokes", "Shows WASD, space and mouse buttons lighting up as you press them.", Items.LEVER, false, 0.0f, 0.18f, Module.Cat.HUD, Module.Cat.PVP);
            this.mouse = this.bool("mouse", "Mouse buttons", "Show LMB / RMB.", true);
            this.showCps = this.bool("cps", "CPS on mouse", "Show clicks per second on the mouse keys.", true);
            this.space = this.bool("space", "Space bar", "Show the space bar.", true);
            this.pressed = this.color("pressed", "Pressed colour", "Key colour while held (redstone by default).", -521984486);
            this.idle = this.color("idle", "Idle colour", "Key colour when not held.", 0x70000000);
            this.text = this.color("textColor", "Text colour", "Letters on the keys.", -1);
        }

        @Override
        public void layout(Draw draw, Minecraft minecraft, boolean bl) {
            this.w = 70.0f;
            this.h = 46 + (this.mouse.v ? 22 : 0) + (this.space.v ? 14 : 0);
        }

        @Override
        public void draw(Draw draw, Minecraft minecraft, boolean bl) {
            long l = System.currentTimeMillis();
            float f = this.last == 0L ? 0.0f : Math.min(0.1f, (float)(l - this.last) / 1000.0f);
            this.last = l;
            Options options = minecraft.options;
            boolean[] blArray = new boolean[]{options.keyUp.isDown(), options.keyLeft.isDown(), options.keyDown.isDown(), options.keyRight.isDown(), options.keyAttack.isDown(), options.keyUse.isDown(), options.keyJump.isDown()};
            for (int i = 0; i < 7; ++i) {
                float f2 = blArray[i] ? 1.0f : 0.0f;
                int n = i;
                this.anim[n] = this.anim[n] + (f2 - this.anim[i]) * Math.min(1.0f, f * 18.0f);
            }
            this.key(draw, 24.0f, 0.0f, 22.0f, 22.0f, "W", this.anim[0]);
            this.key(draw, 0.0f, 24.0f, 22.0f, 22.0f, "A", this.anim[1]);
            this.key(draw, 24.0f, 24.0f, 22.0f, 22.0f, "S", this.anim[2]);
            this.key(draw, 48.0f, 24.0f, 22.0f, 22.0f, "D", this.anim[3]);
            float f3 = 48.0f;
            if (this.mouse.v) {
                this.key(draw, 0.0f, f3, 34.0f, 20.0f, (String)(this.showCps.v ? "LMB " + Track.cpsLeft() : "LMB"), this.anim[4]);
                this.key(draw, 36.0f, f3, 34.0f, 20.0f, (String)(this.showCps.v ? "RMB " + Track.cpsRight() : "RMB"), this.anim[5]);
                f3 += 22.0f;
            }
            if (this.space.v) {
                draw.fill(0.0f, f3, 70.0f, f3 + 12.0f, Colors.mix(this.idle.get(), this.pressed.get(), this.anim[6]));
                draw.fill(24.0f, f3 + 5.0f, 46.0f, f3 + 7.0f, Colors.mix(this.text.get(), -1, this.anim[6]));
            }
        }

        private void key(Draw draw, float f, float f2, float f3, float f4, String string, float f5) {
            draw.fill(f, f2, f + f3, f2 + f4, Colors.mix(this.idle.get(), this.pressed.get(), f5));
            if (f5 > 0.05f) {
                draw.fill(f, f2 + f4 - 1.0f, f + f3, f2 + f4, Colors.alpha(-42436, f5));
            }
            draw.textCentered(string, f + f3 / 2.0f, f2 + (f4 - 8.0f) / 2.0f, this.text.get(), false);
        }
    }

    static final class Ping
    extends TextHud {
        Ping() {
            super("ping", "Ping", "Your connection delay to the server in milliseconds.", Items.ENDER_PEARL, false, 0.0f, 0.12f, Module.Cat.HUD);
        }

        @Override
        protected String text(Minecraft minecraft, boolean bl) {
            if (minecraft.player == null || minecraft.getConnection() == null) {
                return bl ? "42 ms" : null;
            }
            if (minecraft.isLocalServer()) {
                return "0 ms";
            }
            PlayerInfo playerInfo = minecraft.getConnection().getPlayerInfo(minecraft.player.getUUID());
            return playerInfo == null ? "? ms" : playerInfo.getLatency() + " ms";
        }
    }

    static final class Tps
    extends TextHud {
        Tps() {
            super("tps", "TPS Counter", "Estimates how fast the server is running (20 = full speed).", Items.REPEATER, false, 0.0f, 0.3f, Module.Cat.HUD);
        }

        @Override
        protected String text(Minecraft minecraft, boolean bl) {
            if (!Track.tpsKnown()) {
                return bl ? "20.0 TPS" : "-- TPS";
            }
            return String.format(Locale.ROOT, "%.1f TPS", Track.tps());
        }

        @Override
        protected int color(Minecraft minecraft) {
            double d = Track.tps();
            if (!Track.tpsKnown() || d >= 18.5) {
                return this.textColor.get();
            }
            return d >= 15.0 ? -11654 : -42422;
        }
    }

    static final class Coords
    extends HudModule {
        final Setting.Bool facing;
        final Setting.Bool other;
        final Setting.Bool biome;
        final Setting.Bool bg;
        final Setting.Color txt;
        private final String[] lines = new String[4];
        private int count;

        Coords() {
            super("coords", "Coordinates", "Your X Y Z position, facing direction and (optionally) Nether/Overworld coords.", Items.MAP, false, 0.0f, 0.42f, Module.Cat.HUD, Module.Cat.SURVIVAL);
            this.facing = this.bool("facing", "Show facing", "Which way you're looking (North, East...).", true);
            this.other = this.bool("other", "Nether / Overworld coords", "Also show the matching position in the other dimension.", false);
            this.biome = this.bool("biome", "Show biome", "Add the biome you're in.", false);
            this.bg = this.bool("background", "Background", "Dark box behind the text.", true);
            this.txt = this.color("textColor", "Text colour", "Colour of the text.", -1);
        }

        @Override
        public void layout(Draw draw, Minecraft minecraft, boolean bl) {
            this.count = 0;
            double d = 120.5;
            double d2 = 64.0;
            double d3 = -340.5;
            String string = "overworld";
            if (minecraft.player != null) {
                d = minecraft.player.getX();
                d2 = minecraft.player.getY();
                d3 = minecraft.player.getZ();
                if (minecraft.level != null) {
                    string = minecraft.level.dimension() == Level.NETHER ? "nether" : (minecraft.level.dimension() == Level.END ? "end" : "overworld");
                }
            }
            this.lines[this.count++] = String.format(Locale.ROOT, "X %.1f  Y %.0f  Z %.1f", d, d2, d3);
            if (this.facing.v) {
                this.lines[this.count++] = "Facing " + InfoHuds.facingText(minecraft);
            }
            if (this.other.v && !string.equals("end")) {
                boolean bl2 = string.equals("nether");
                double d4 = bl2 ? 8.0 : 0.125;
                this.lines[this.count++] = String.format(Locale.ROOT, "%s X %.0f  Z %.0f", bl2 ? "Overworld" : "Nether", d * d4, d3 * d4);
            }
            if (this.biome.v) {
                this.lines[this.count++] = "Biome " + Biome.name(minecraft, bl);
            }
            float f = 0.0f;
            for (int i = 0; i < this.count; ++i) {
                f = Math.max(f, (float)draw.width(this.lines[i]));
            }
            this.w = f + (float)(this.bg.v ? 8 : 0);
            this.h = this.count * 10 + (this.bg.v ? 6 : -1);
        }

        @Override
        public void draw(Draw draw, Minecraft minecraft, boolean bl) {
            float f;
            float f2 = f = this.bg.v ? 4.0f : 0.0f;
            if (this.bg.v) {
                draw.fill(0.0f, 0.0f, this.w, this.h, 0x6F000000);
                draw.fill(0.0f, this.h - 1.0f, this.w, this.h, Colors.alpha(-1890790, 0.85f));
            }
            for (int i = 0; i < this.count; ++i) {
                draw.text(this.lines[i], f, f + (float)(i * 10), this.txt.get(), true);
            }
        }
    }

    static final class Compass
    extends HudModule {
        final Setting.Num width = this.num("width", "Width", "How wide the bar is.", 160.0, 80.0, 300.0, 10.0, "px");
        final Setting.Color marker = this.color("marker", "Marker colour", "The centre marker.", -1890790);
        final Setting.Bool degrees = this.bool("degrees", "Show degrees", "Number of degrees under the bar.", true);

        Compass() {
            super("compass", "Compass", "A scrolling compass bar showing which way you're facing.", Items.SPYGLASS, false, 0.5f, 0.0f, Module.Cat.HUD, Module.Cat.SURVIVAL);
        }

        @Override
        public void layout(Draw draw, Minecraft minecraft, boolean bl) {
            this.w = this.width.f();
            this.h = this.degrees.v ? 26.0f : 16.0f;
        }

        @Override
        public void draw(Draw draw, Minecraft minecraft, boolean bl) {
            float f = minecraft.player == null ? 180.0f : minecraft.player.getYRot();
            float f2 = ((f + 180.0f) % 360.0f + 360.0f) % 360.0f;
            draw.fill(0.0f, 0.0f, this.w, 16.0f, 0x6F000000);
            draw.fill(0.0f, 15.0f, this.w, 16.0f, Colors.alpha(-1890790, 0.6f));
            float f3 = this.w / 120.0f;
            String[] stringArray = new String[]{"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
            draw.scissor(Math.round(draw.sx(0.0f)), Math.round(draw.sy(0.0f)), Math.round(draw.sx(this.w)), Math.round(draw.sy(16.0f)));
            for (int i = -75; i <= 90; i += 15) {
                float f4 = (float)Math.round((f2 + (float)i) / 15.0f) * 15.0f;
                float f5 = f4 - f2;
                if (f5 < -62.0f || f5 > 62.0f) continue;
                float f6 = this.w / 2.0f + f5 * f3;
                int n = ((int)f4 % 360 + 360) % 360;
                if (n % 45 == 0) {
                    String string = stringArray[n / 45];
                    draw.textCentered(string, f6, 4.0f, string.equals("N") ? -42422 : -1, true);
                    continue;
                }
                draw.fill(f6 - 0.5f, 6.0f, f6 + 0.5f, 11.0f, -1426063361);
            }
            draw.noScissor();
            draw.fill(this.w / 2.0f - 1.0f, 0.0f, this.w / 2.0f + 1.0f, 3.0f, this.marker.get());
            draw.fill(this.w / 2.0f - 1.0f, 13.0f, this.w / 2.0f + 1.0f, 16.0f, this.marker.get());
            if (this.degrees.v) {
                draw.textCentered(Math.round(f2) % 360 + "\u00b0", this.w / 2.0f, 18.0f, -2236963, true);
            }
        }
    }

    static final class Speed
    extends TextHud {
        final Setting.Choice unit = this.choice("unit", "Unit", "Blocks per second or km/h.", 0, "blocks/s", "km/h");

        Speed() {
            super("speed", "Speed", "How fast you're moving horizontally.", Items.FEATHER, false, 0.0f, 0.36f, Module.Cat.HUD);
        }

        @Override
        protected String text(Minecraft minecraft, boolean bl) {
            double d = Track.speed();
            return this.unit.v == 1 ? String.format(Locale.ROOT, "%.1f km/h", d * 3.6) : String.format(Locale.ROOT, "%.2f b/s", d);
        }
    }

    static final class Clock
    extends TextHud {
        final Setting.Bool h24 = this.bool("h24", "24-hour", "Use 24-hour time.", false);
        final Setting.Bool seconds = this.bool("seconds", "Seconds", "Show seconds.", false);

        Clock() {
            super("clock", "Clock", "The real-world time.", Items.CLOCK, false, 1.0f, 0.0f, Module.Cat.HUD);
        }

        @Override
        protected String text(Minecraft minecraft, boolean bl) {
            String string = (this.h24.v ? "HH:mm" : "h:mm") + (this.seconds.v ? ":ss" : "") + (this.h24.v ? "" : " a");
            return LocalTime.now().format(DateTimeFormatter.ofPattern(string, Locale.ENGLISH));
        }
    }

    static final class Stopwatch
    extends TextHud {
        final Setting.Key resetKey = this.keySetting("resetKey", "Reset key", "Clears the stopwatch.", -1);
        private long startedAt;
        private long accumulated;
        private boolean running;

        Stopwatch() {
            super("stopwatch", "Stopwatch", "Press its key to start / pause, the reset key to clear it.", Items.REDSTONE_LAMP, false, 1.0f, 0.06f, Module.Cat.HUD);
            this.action("reset", "Reset", "Set back to 0:00.00.", () -> "RESET", this::reset);
        }

        @Override
        public boolean usesKey() {
            return true;
        }

        @Override
        public String keyLabel() {
            return "Start / pause key";
        }

        @Override
        public void onKey(Minecraft minecraft) {
            if (!this.enabled) {
                return;
            }
            if (this.running) {
                this.accumulated += System.currentTimeMillis() - this.startedAt;
                this.running = false;
            } else {
                this.startedAt = System.currentTimeMillis();
                this.running = true;
            }
        }

        @Override
        public void onAnyKey(Minecraft minecraft, int n) {
            if (n == this.resetKey.v && n != -1) {
                this.reset();
            }
        }

        void reset() {
            this.running = false;
            this.accumulated = 0L;
        }

        @Override
        protected String text(Minecraft minecraft, boolean bl) {
            long l = this.accumulated + (this.running ? System.currentTimeMillis() - this.startedAt : 0L);
            long l2 = l / 60000L;
            long l3 = l / 1000L % 60L;
            long l4 = l / 10L % 100L;
            return String.format(Locale.ROOT, "%d:%02d.%02d", l2, l3, l4);
        }

        @Override
        protected int color(Minecraft minecraft) {
            return this.running ? -7536786 : this.textColor.get();
        }
    }

    static final class DayCounter
    extends TextHud {
        DayCounter() {
            super("day", "Day Counter", "Which in-game day it is.", Items.CAMPFIRE, false, 1.0f, 0.12f, Module.Cat.HUD, Module.Cat.SURVIVAL);
        }

        @Override
        protected String text(Minecraft minecraft, boolean bl) {
            if (minecraft.level == null) {
                return "Day 1";
            }
            return "Day " + (minecraft.level.getOverworldClockTime() / 24000L + 1L);
        }
    }

    static final class Playtime
    extends TextHud {
        Playtime() {
            super("playtime", "Playtime", "How long you've been playing this session.", Items.BREAD, false, 1.0f, 0.18f, Module.Cat.HUD);
        }

        @Override
        protected String text(Minecraft minecraft, boolean bl) {
            long l = Track.sessionMillis() / 1000L;
            return String.format(Locale.ROOT, "%d:%02d:%02d", l / 3600L, l / 60L % 60L, l % 60L);
        }
    }

    static final class ServerAddress
    extends TextHud {
        ServerAddress() {
            super("server", "Server Address", "The server you're playing on.", Items.NAME_TAG, false, 1.0f, 0.24f, Module.Cat.HUD);
        }

        @Override
        protected String text(Minecraft minecraft, boolean bl) {
            ServerData serverData = minecraft.getCurrentServer();
            if (serverData != null) {
                return serverData.ip;
            }
            return minecraft.isLocalServer() ? "Singleplayer" : (bl ? "play.server.net" : null);
        }
    }

    static final class Biome
    extends TextHud {
        Biome() {
            super("biome", "Biome", "The biome you're standing in.", Items.GRASS_BLOCK, false, 1.0f, 0.3f, Module.Cat.HUD, Module.Cat.SURVIVAL);
        }

        @Override
        protected String text(Minecraft minecraft, boolean bl) {
            return Biome.name(minecraft, bl);
        }

        static String name(Minecraft minecraft, boolean bl) {
            if (minecraft.level == null || minecraft.player == null) {
                return "Plains";
            }
            BlockPos blockPos = minecraft.player.blockPosition();
            return minecraft.level.getBiome(blockPos).unwrapKey().map(resourceKey -> Component.translatable((String)resourceKey.identifier().toLanguageKey("biome")).getString()).orElse("Unknown");
        }
    }

    static final class ChunkCoords
    extends TextHud {
        ChunkCoords() {
            super("chunk", "Chunk Coordinates", "Which chunk you're in, and where inside it.", Items.SCAFFOLDING, false, 1.0f, 0.36f, Module.Cat.HUD, Module.Cat.SURVIVAL);
        }

        @Override
        protected String text(Minecraft minecraft, boolean bl) {
            if (minecraft.player == null) {
                return "Chunk 7, -22  (8, 4)";
            }
            BlockPos blockPos = minecraft.player.blockPosition();
            return "Chunk " + (blockPos.getX() >> 4) + ", " + (blockPos.getZ() >> 4) + "  (" + (blockPos.getX() & 0xF) + ", " + (blockPos.getZ() & 0xF) + ")";
        }
    }

    static final class Memory
    extends TextHud {
        Memory() {
            super("memory", "Memory Usage", "How much of Minecraft's memory is in use.", Items.CHEST, false, 1.0f, 0.42f, Module.Cat.HUD);
        }

        @Override
        protected String text(Minecraft minecraft, boolean bl) {
            Runtime runtime = Runtime.getRuntime();
            long l = runtime.totalMemory() - runtime.freeMemory();
            long l2 = runtime.maxMemory();
            return String.format(Locale.ROOT, "Mem %d%% %d/%dMB", l * 100L / l2, l >> 20, l2 >> 20);
        }
    }
}

