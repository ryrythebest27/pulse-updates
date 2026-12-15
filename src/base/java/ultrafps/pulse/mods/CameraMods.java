/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Camera
 *  net.minecraft.client.CameraType
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.Options
 *  net.minecraft.client.Screenshot
 *  net.minecraft.client.player.LocalPlayer
 *  net.minecraft.network.chat.Component
 *  net.minecraft.util.Mth
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.phys.Vec3
 */
package ultrafps.pulse.mods;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;

public final class CameraMods {
    static Freelook freelook;
    static Freecam freecam;
    static Zoom zoom;
    static FovChanger fovChanger;
    static ThirdPerson thirdPerson;
    static Roll roll;
    static CameraPath path;
    static ScreenshotMode screenshot;

    private CameraMods() {
    }

    public static void register() {
        freelook = Pulse.add(new Freelook());
        freecam = Pulse.add(new Freecam());
        zoom = Pulse.add(new Zoom());
        Pulse.add(new Cinematic());
        roll = Pulse.add(new Roll());
        fovChanger = Pulse.add(new FovChanger());
        thirdPerson = Pulse.add(new ThirdPerson());
        Pulse.add(new Snaplook());
        path = Pulse.add(new CameraPath());
        screenshot = Pulse.add(new ScreenshotMode());
        Pulse.add(new CameraShake());
    }

    public static boolean forceDetached() {
        return freecam != null && freecam.active() && CameraMods.freecam.on || path != null && path.active() && CameraMods.path.playing || freelook != null && freelook.active() && CameraMods.freelook.on && CameraMods.freelook.thirdPerson.v;
    }

    public static boolean hideHand() {
        return freecam != null && freecam.active() && CameraMods.freecam.on && CameraMods.freecam.showHand.v || path != null && path.active() && CameraMods.path.playing;
    }

    public static boolean blockInteraction() {
        return freecam != null && freecam.active() && CameraMods.freecam.on || path != null && path.active() && CameraMods.path.playing;
    }

    public static boolean freelookActive() {
        return freelook != null && freelook.active() && CameraMods.freelook.on;
    }

    public static float freelookYaw(float f) {
        return CameraMods.freelookActive() ? CameraMods.freelook.yaw : f;
    }

    public static float freelookPitch(float f) {
        return CameraMods.freelookActive() ? CameraMods.freelook.pitch : f;
    }

    public static Vec3 overridePosition(float f, float[] fArray) {
        if (path != null && path.active() && CameraMods.path.playing) {
            fArray[0] = CameraMods.path.yaw;
            fArray[1] = CameraMods.path.pitch;
            return CameraMods.path.pos;
        }
        if (freecam != null && freecam.active() && CameraMods.freecam.on) {
            fArray[0] = CameraMods.freecam.yaw;
            fArray[1] = CameraMods.freecam.pitch;
            return CameraMods.freecam.prevPos.lerp(CameraMods.freecam.pos, (double)f);
        }
        return null;
    }

    public static boolean turn(LocalPlayer localPlayer, double d, double d2) {
        if (freecam != null && freecam.active() && CameraMods.freecam.on) {
            CameraMods.freecam.yaw += (float)(d * 0.15);
            CameraMods.freecam.pitch = Mth.clamp((float)(CameraMods.freecam.pitch + (float)(d2 * 0.15)), (float)-90.0f, (float)90.0f);
            return true;
        }
        if (CameraMods.freelookActive()) {
            CameraMods.freelook.yaw += (float)(d * 0.15);
            CameraMods.freelook.pitch = Mth.clamp((float)(CameraMods.freelook.pitch + (float)(d2 * 0.15) * (float)(CameraMods.freelook.invert.v ? -1 : 1)), (float)-90.0f, (float)90.0f);
            return true;
        }
        return false;
    }

    public static double sensitivity() {
        if (zoom != null && zoom.zooming() && CameraMods.zoom.sensitivity.v) {
            return Math.max(0.05, (double)CameraMods.zoom.factor);
        }
        return 1.0;
    }

    public static boolean scroll(double d) {
        if (!(zoom != null && zoom.active() && CameraMods.zoom.scroll.v && CameraMods.held(CameraMods.zoom.key) && d != 0.0)) {
            return false;
        }
        CameraMods.zoom.extra = Mth.clamp((float)(CameraMods.zoom.extra * (d > 0.0 ? 1.25f : 0.8f)), (float)0.25f, (float)8.0f);
        return true;
    }

    private static boolean held(Setting.Key key) {
        return Module.held(key);
    }

    public static float fov(float f) {
        float f2 = f;
        if (fovChanger != null && fovChanger.active()) {
            int n = (Integer)Minecraft.getInstance().options.fov().get();
            float f3 = n > 0 ? f / (float)n : 1.0f;
            f2 = CameraMods.fovChanger.fov.f() * (CameraMods.fovChanger.dynamic.v ? f3 : 1.0f);
        }
        if (zoom != null && zoom.active()) {
            f2 *= CameraMods.zoom.factor;
        }
        return f2;
    }

    public static float thirdPersonDistance(float f) {
        return thirdPerson != null && thirdPerson.active() ? CameraMods.thirdPerson.distance.f() : f;
    }

    public static boolean thirdPersonNoClip() {
        return thirdPerson != null && thirdPerson.active() && CameraMods.thirdPerson.noClip.v;
    }

    public static float roll() {
        return roll != null && roll.active() ? CameraMods.roll.current : 0.0f;
    }

    public static boolean screenshotHidingHud() {
        return screenshot != null && screenshot.active() && screenshot.hidingHud();
    }

    static String fmt(double d) {
        return String.format(Locale.ROOT, "%.1f", d);
    }

    static Component lit(String string) {
        return Component.literal((String)string);
    }

    static final class Freelook
    extends Module {
        final Setting.Choice mode = this.choice("mode", "Key mode", "Hold the key, or press once to turn on / off.", 0, "Hold", "Toggle");
        final Setting.Bool thirdPerson = this.bool("thirdPerson", "Third person", "Switch to a camera behind you while freelooking.", true);
        final Setting.Bool invert = this.bool("invert", "Invert up/down", "Flip vertical mouse movement while freelooking.", false);
        boolean on;
        float yaw;
        float pitch;

        Freelook() {
            super("freelook", "Freelook", "Look around your character without turning where you're facing or walking.", Items.ENDER_EYE, true, 226, Module.Cat.CAMERA, Module.Cat.PVP);
        }

        @Override
        public String keyLabel() {
            return "Freelook key";
        }

        @Override
        public void onKey(Minecraft minecraft) {
            if (!this.enabled) {
                return;
            }
            if (this.mode.v == 1) {
                this.set(minecraft, !this.on);
            }
        }

        void set(Minecraft minecraft, boolean bl) {
            if (bl == this.on) {
                return;
            }
            this.on = bl;
            if (bl && minecraft.player != null) {
                this.yaw = minecraft.player.getYRot();
                this.pitch = minecraft.player.getXRot();
            }
        }

        @Override
        public void frame(Minecraft minecraft) {
            if (this.mode.v == 0) {
                this.set(minecraft, Freelook.held(this.key) && minecraft.player != null);
            }
            if (minecraft.player == null) {
                this.on = false;
            }
        }

        @Override
        protected void onDisable() {
            this.on = false;
        }
    }

    static final class Freecam
    extends Module {
        final Setting.Num speed;
        final Setting.Bool showHand;
        boolean on;
        Vec3 pos = Vec3.ZERO;
        Vec3 prevPos = Vec3.ZERO;
        float yaw;
        float pitch;

        Freecam() {
            super("freecam", "Freecam", "Press the key to fly the camera away from your body; press again to come back. Your player stays still. (Some servers don't allow this.)", Items.PHANTOM_MEMBRANE, false, 63, Module.Cat.CAMERA);
            this.speed = this.num("speed", "Fly speed", "How fast the camera moves.", 1.0, 0.1, 5.0, 0.1, "x");
            this.showHand = this.bool("hand", "Hide hand", "Hide your hand while flying around.", true);
        }

        @Override
        public String keyLabel() {
            return "Start / stop flying";
        }

        @Override
        public void onKey(Minecraft minecraft) {
            if (!this.enabled) {
                return;
            }
            if (this.on) {
                this.stop();
            } else {
                this.start(minecraft);
            }
            Pulse.toast("Freecam " + (this.on ? "ON" : "OFF"), this.on);
        }

        void start(Minecraft minecraft) {
            Camera camera = minecraft.gameRenderer.mainCamera();
            if (minecraft.player == null || !camera.isInitialized()) {
                return;
            }
            this.prevPos = this.pos = camera.position();
            this.yaw = minecraft.player.getYRot();
            this.pitch = minecraft.player.getXRot();
            this.on = true;
        }

        void stop() {
            this.on = false;
        }

        @Override
        protected void onDisable() {
            this.stop();
        }

        @Override
        public void tick(Minecraft minecraft) {
            double d;
            if (minecraft.player == null) {
                this.on = false;
                return;
            }
            if (!this.on) {
                return;
            }
            this.prevPos = this.pos;
            if (minecraft.gui.screen() != null) {
                return;
            }
            Options options = minecraft.options;
            double d2 = (options.keyUp.isDown() ? 1 : 0) - (options.keyDown.isDown() ? 1 : 0);
            double d3 = (options.keyLeft.isDown() ? 1 : 0) - (options.keyRight.isDown() ? 1 : 0);
            double d4 = (options.keyJump.isDown() ? 1 : 0) - (options.keyShift.isDown() ? 1 : 0);
            double d5 = this.speed.v * (options.keySprint.isDown() ? 2.5 : 1.0) * 0.5;
            double d6 = Math.toRadians(this.yaw);
            double d7 = Math.toRadians(this.pitch);
            double d8 = -Math.sin(d6) * Math.cos(d7);
            double d9 = -Math.sin(d7);
            double d10 = Math.cos(d6) * Math.cos(d7);
            double d11 = Math.cos(d6);
            Vec3 vec3 = new Vec3(d8 * d2 + d11 * d3, d9 * d2 + d4, d10 * d2 + (d = Math.sin(d6)) * d3);
            if (vec3.lengthSqr() > 1.0E-6) {
                this.pos = this.pos.add(vec3.normalize().scale(d5));
            }
        }
    }

    static final class Zoom
    extends Module {
        final Setting.Num level = this.num("level", "Zoom amount", "How far the key zooms in.", 4.0, 1.5, 20.0, 0.5, "x");
        final Setting.Bool smooth = this.bool("smooth", "Smooth", "Glide in and out instead of snapping.", true);
        final Setting.Bool scroll = this.bool("scroll", "Scroll to adjust", "Mouse wheel changes zoom while held.", true);
        final Setting.Bool cinematic;
        final Setting.Bool sensitivity = this.bool("sensitivity", "Slower mouse when zoomed", "Turns slower the more you zoom, so aiming stays easy.", true);
        float factor = 1.0f;
        float target = 1.0f;
        float extra = 1.0f;
        private long last;
        private boolean smoothSet;

        Zoom() {
            super("zoom", "Smooth Zoom", "Hold the key to zoom in. Scroll while zooming to zoom more or less.", Items.SPYGLASS, true, 6, Module.Cat.CAMERA, Module.Cat.PVP);
            this.cinematic = this.bool("cinematic", "Cinematic camera while zoomed", "Smooth, floaty camera movement while zoomed.", false);
        }

        @Override
        public String keyLabel() {
            return "Hold to zoom";
        }

        @Override
        public void onKey(Minecraft minecraft) {
        }

        @Override
        public void frame(Minecraft minecraft) {
            boolean bl = Zoom.held(this.key);
            if (!bl) {
                this.extra = 1.0f;
            }
            this.target = bl ? 1.0f / (this.level.f() * this.extra) : 1.0f;
            long l = System.nanoTime();
            float f = this.last == 0L ? 0.016f : Math.min(0.1f, (float)(l - this.last) / 1.0E9f);
            this.last = l;
            float f2 = this.factor = this.smooth.v ? this.factor + (this.target - this.factor) * Math.min(1.0f, f * 14.0f) : this.target;
            if (Math.abs(this.factor - this.target) < 0.001f) {
                this.factor = this.target;
            }
            if (this.cinematic.v) {
                if (bl && !minecraft.options.smoothCamera) {
                    minecraft.options.smoothCamera = true;
                    this.smoothSet = true;
                } else if (!bl && this.smoothSet) {
                    minecraft.options.smoothCamera = false;
                    this.smoothSet = false;
                }
            }
        }

        boolean zooming() {
            return this.active() && this.factor < 0.999f;
        }

        @Override
        protected void onDisable() {
            this.factor = 1.0f;
        }
    }

    static final class Cinematic
    extends Module {
        Cinematic() {
            super("cinematic", "Cinematic Camera", "Smooth, film-like camera movement (same as the game's F8 smooth camera).", Items.ITEM_FRAME, false, -1, Module.Cat.CAMERA);
        }

        @Override
        protected void onEnable() {
            Minecraft.getInstance().options.smoothCamera = true;
        }

        @Override
        protected void onDisable() {
            Minecraft.getInstance().options.smoothCamera = false;
        }
    }

    static final class Roll
    extends Module {
        final Setting.Num angle = this.num("angle", "Roll angle", "How far the camera tilts (negative = left).", 10.0, -45.0, 45.0, 1.0, "\u00b0");
        final Setting.Key holdKey = this.keySetting("holdKey", "Hold-to-roll key", "If set, the tilt only happens while this key is held.", -1);
        float current;

        Roll() {
            super("roll", "Camera Roll", "Tilt the camera sideways, all the time or while holding a key.", Items.TRIPWIRE_HOOK, false, -1, Module.Cat.CAMERA);
        }

        @Override
        public void frame(Minecraft minecraft) {
            float f = this.holdKey.v == -1 || Roll.held(this.holdKey) ? this.angle.f() : 0.0f;
            this.current += (f - this.current) * 0.2f;
        }

        @Override
        protected void onDisable() {
            this.current = 0.0f;
        }
    }

    static final class FovChanger
    extends Module {
        final Setting.Num fov = this.num("fov", "Field of view", "Base field of view.", 90.0, 30.0, 150.0, 1.0, "\u00b0");
        final Setting.Bool dynamic = this.bool("dynamic", "Dynamic FOV", "Let sprinting, speed and bows change the FOV.", true);

        FovChanger() {
            super("fov", "Advanced FOV Changer", "Set any field of view (even past 110) and choose whether sprinting / effects change it.", Items.GLASS, false, -1, Module.Cat.CAMERA);
        }
    }

    static final class ThirdPerson
    extends Module {
        final Setting.Num distance = this.num("distance", "Distance", "How far behind you the camera sits.", 4.0, 1.0, 16.0, 0.5, " blocks");
        final Setting.Bool noClip = this.bool("noClip", "Pass through walls", "Don't pull the camera in when there's a wall behind you.", false);
        final Setting.Bool skipFront = this.bool("skipFront", "Skip front view", "F5 only switches between first person and behind you.", false);

        ThirdPerson() {
            super("thirdperson", "Third-Person Camera", "Change how far the third-person camera sits, let it pass through walls, skip the front view.", Items.ARMOR_STAND, false, -1, Module.Cat.CAMERA);
        }

        @Override
        public void tick(Minecraft minecraft) {
            if (this.skipFront.v && minecraft.options.getCameraType() == CameraType.THIRD_PERSON_FRONT && !Snaplook.active) {
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
            }
        }
    }

    static final class Snaplook
    extends Module {
        static boolean active;
        final Setting.Choice view = this.choice("view", "View", "What the key shows while held.", 0, "Front (face)", "Behind");
        private CameraType before;

        Snaplook() {
            super("snaplook", "Snaplook", "Hold a key to look at yourself (or behind) for a moment.", Items.PLAYER_HEAD, false, 25, Module.Cat.CAMERA, Module.Cat.PVP);
        }

        @Override
        public String keyLabel() {
            return "Hold to snaplook";
        }

        @Override
        public void onKey(Minecraft minecraft) {
        }

        @Override
        public void frame(Minecraft minecraft) {
            boolean bl = Snaplook.held(this.key);
            if (bl && !active) {
                active = true;
                this.before = minecraft.options.getCameraType();
                minecraft.options.setCameraType(this.view.v == 0 ? CameraType.THIRD_PERSON_FRONT : CameraType.THIRD_PERSON_BACK);
            } else if (!bl && active) {
                active = false;
                if (this.before != null) {
                    minecraft.options.setCameraType(this.before);
                }
            }
        }
    }

    static final class CameraPath
    extends Module {
        final Setting.Key addKey;
        final Setting.Num seconds;
        final Setting.Bool loop;
        final List<Point> points = new ArrayList<Point>();
        boolean playing;
        long startedAt;
        Vec3 pos = Vec3.ZERO;
        float yaw;
        float pitch;

        CameraPath() {
            super("camerapath", "Camera Path Recording", "Mark camera spots, then play a smooth cinematic flight through them (great with Freecam).", Items.MINECART, false, 14, Module.Cat.CAMERA);
            this.addKey = this.keySetting("addKey", "Add point key", "Saves the current camera position as the next point.", 13);
            this.seconds = this.num("seconds", "Seconds per point", "How long the camera takes between two points.", 3.0, 0.5, 20.0, 0.5, "s");
            this.loop = this.bool("loop", "Loop", "Start again from the first point at the end.", false);
            this.action("clear", "Clear points", "Delete all points.", () -> this.points.size() + " POINTS - CLEAR", () -> {
                this.points.clear();
                this.playing = false;
            });
        }

        @Override
        public String keyLabel() {
            return "Play / stop key";
        }

        @Override
        public void onKey(Minecraft minecraft) {
            if (!this.enabled) {
                return;
            }
            if (this.playing) {
                this.playing = false;
                Pulse.toast("Camera path stopped", false);
            } else if (this.points.size() >= 2) {
                this.playing = true;
                this.startedAt = System.currentTimeMillis();
                Pulse.toast("Playing camera path", true);
            } else {
                Pulse.toast("Add at least 2 points first", false);
            }
        }

        @Override
        public void onAnyKey(Minecraft minecraft, int n) {
            if (n != this.addKey.v || n == -1) {
                return;
            }
            Camera camera = minecraft.gameRenderer.mainCamera();
            if (!camera.isInitialized()) {
                return;
            }
            this.points.add(new Point(camera.position(), camera.yRot(), camera.xRot()));
            Pulse.toast("Point " + this.points.size() + " saved", true);
        }

        @Override
        public void frame(Minecraft minecraft) {
            int n;
            if (!this.playing) {
                return;
            }
            float f = (float)(System.currentTimeMillis() - this.startedAt) / 1000.0f / this.seconds.f();
            if (f >= (float)(n = this.points.size() - 1)) {
                if (this.loop.v) {
                    this.startedAt = System.currentTimeMillis();
                    f = 0.0f;
                } else {
                    this.playing = false;
                    return;
                }
            }
            int n2 = Math.min(n - 1, (int)f);
            float f2 = f - (float)n2;
            Point point = this.points.get(Math.max(0, n2 - 1));
            Point point2 = this.points.get(n2);
            Point point3 = this.points.get(n2 + 1);
            Point point4 = this.points.get(Math.min(n, n2 + 2));
            this.pos = new Vec3(CameraPath.cr(point.pos.x, point2.pos.x, point3.pos.x, point4.pos.x, f2), CameraPath.cr(point.pos.y, point2.pos.y, point3.pos.y, point4.pos.y, f2), CameraPath.cr(point.pos.z, point2.pos.z, point3.pos.z, point4.pos.z, f2));
            float f3 = point2.yaw;
            float f4 = f3 + Mth.wrapDegrees((float)(point3.yaw - f3));
            float f5 = f3 - Mth.wrapDegrees((float)(f3 - point.yaw));
            float f6 = f4 + Mth.wrapDegrees((float)(point4.yaw - point3.yaw));
            this.yaw = (float)CameraPath.cr(f5, f3, f4, f6, f2);
            this.pitch = (float)CameraPath.cr(point.pitch, point2.pitch, point3.pitch, point4.pitch, f2);
        }

        private static double cr(double d, double d2, double d3, double d4, double d5) {
            double d6 = d5 * d5;
            double d7 = d6 * d5;
            return 0.5 * (2.0 * d2 + (-d + d3) * d5 + (2.0 * d - 5.0 * d2 + 4.0 * d3 - d4) * d6 + (-d + 3.0 * d2 - 3.0 * d3 + d4) * d7);
        }

        @Override
        protected void onDisable() {
            this.playing = false;
        }

        record Point(Vec3 pos, float yaw, float pitch) {
        }
    }

    static final class ScreenshotMode
    extends Module {
        int countdown = -1;
        boolean hidHud;

        ScreenshotMode() {
            super("screenshot", "Screenshot Mode", "One key hides the HUD, takes a clean screenshot and brings the HUD back.", Items.PAINTING, true, 64, Module.Cat.CAMERA);
        }

        @Override
        public String keyLabel() {
            return "Clean screenshot key";
        }

        @Override
        public void onKey(Minecraft minecraft) {
            if (!this.enabled || this.countdown >= 0) {
                return;
            }
            boolean bl = this.hidHud = !minecraft.gui.hud.isHidden();
            if (this.hidHud) {
                minecraft.gui.hud.toggle();
            }
            this.countdown = 3;
        }

        boolean hidingHud() {
            return this.countdown >= 0;
        }

        @Override
        public void frame(Minecraft minecraft) {
            if (this.countdown < 0) {
                return;
            }
            if (--this.countdown > 0) {
                return;
            }
            this.countdown = -1;
            Screenshot.grab((Minecraft)minecraft, (boolean)false);
            if (this.hidHud && minecraft.gui.hud.isHidden()) {
                minecraft.gui.hud.toggle();
            }
        }
    }

    static final class CameraShake
    extends Module {
        final Setting.Num hurt = this.num("hurt", "Hurt shake", "Screen tilt when you take damage.", 0.0, 0.0, 100.0, 5.0, "%");
        final Setting.Num distortion = this.num("distortion", "Distortion effects", "Nausea / portal wobble strength.", 0.0, 0.0, 100.0, 5.0, "%");
        final Setting.Bool bobbing = this.bool("bobbing", "View bobbing", "Camera bobs while walking.", false);

        CameraShake() {
            super("camerashake", "Camera Shake", "How much the screen shakes when you get hurt, wobbles from nausea, and bobs as you walk.", Items.TNT, false, -1, Module.Cat.CAMERA, Module.Cat.PVP);
        }

        @Override
        public void tick(Minecraft minecraft) {
            Options options = minecraft.options;
            double d = this.hurt.v / 100.0;
            double d2 = this.distortion.v / 100.0;
            if ((Double)options.damageTiltStrength().get() != d) {
                options.damageTiltStrength().set(d);
            }
            if ((Double)options.screenEffectScale().get() != d2) {
                options.screenEffectScale().set(d2);
            }
            if ((Boolean)options.bobView().get() != this.bobbing.v) {
                options.bobView().set(this.bobbing.v);
            }
        }
    }
}

