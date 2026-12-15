/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.loader.api.FabricLoader
 *  net.minecraft.client.AttackIndicatorStatus
 *  net.minecraft.client.CloudStatus
 *  net.minecraft.client.InactivityFpsLimit
 *  net.minecraft.client.OptionInstance
 *  net.minecraft.client.Options
 *  net.minecraft.client.PreferredGraphicsApi
 *  net.minecraft.client.gui.GuiGraphicsExtractor
 *  net.minecraft.client.gui.navigation.ScreenRectangle
 *  net.minecraft.client.gui.screens.Screen
 *  net.minecraft.client.input.KeyEvent
 *  net.minecraft.client.input.MouseButtonEvent
 *  net.minecraft.client.renderer.item.ItemStackRenderState
 *  net.minecraft.client.renderer.item.TrackingItemStackRenderState
 *  net.minecraft.client.renderer.state.gui.GuiElementRenderState
 *  net.minecraft.client.renderer.state.gui.GuiItemRenderState
 *  net.minecraft.client.renderer.state.gui.GuiRenderState
 *  net.minecraft.client.renderer.state.gui.GuiTextRenderState
 *  net.minecraft.client.resources.sounds.SimpleSoundInstance
 *  net.minecraft.client.resources.sounds.SoundInstance
 *  net.minecraft.locale.Language
 *  net.minecraft.network.chat.Component
 *  net.minecraft.network.chat.FormattedText
 *  net.minecraft.server.level.ParticleStatus
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.util.FormattedCharSequence
 *  net.minecraft.world.entity.ItemOwner
 *  net.minecraft.world.item.ItemDisplayContext
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.level.ItemLike
 *  net.minecraft.world.level.Level
 *  org.joml.Matrix3x2f
 *  org.joml.Matrix3x2fc
 */
package ultrafps.gui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Random;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.PreferredGraphicsApi;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import ultrafps.Presets;
import ultrafps.UltraFps;
import ultrafps.UltraFpsConfig;
import ultrafps.gui.Mesh;
import ultrafps.mixin.GuiGraphicsExtractorAccessor;

public final class ControlPanelScreen
extends Screen {
    private static final int DIM = -1728053248;
    private static final int TEXT = -1186086;
    private static final int TEXT_DIM = -7699850;
    private static final int TEXT_FAINT = -10857396;
    private static final int RED = -54497;
    private static final int RED_GLOW = 1090464543;
    private static final int WIRE_OFF = -11923444;
    private static final int EDGE_DARK = -16448506;
    private static final int LAMP_CORE = -7261;
    private static final int LAMP_MID = -679364;
    private static final int LAMP_EDGE = -4954849;
    private static final int LAMP_OFF = -12965603;
    private static final int LAMP_OFF_GRID = -14214381;
    private static final int GOLD = -15770;
    private static final int EMERALD = -7536786;
    private static final int DIAMOND = -8392449;
    private static final int GRID = 0xDFFFFFF;
    private static final int IRON_HI = -1447188;
    private static final int IRON = -3618355;
    private static final int IRON_LO = -6381402;
    private static final int IRON_EDGE = -11184291;
    private static final int IRON_TEXT = -14474200;
    private static final int IRON_TEXT_DIM = -10789533;
    private static final int SCREEN = -200405230;
    private static final int GLASS = -16316406;
    private static final int ROW_H = 26;
    private static final int HEADER_ROW_H = 24;
    private static final int GRAPH_BARS = 48;
    private static final int CAT_H = 22;
    private final List<Section> sections = new ArrayList<Section>();
    private final Screen parent;
    private float scroll;
    private float targetScroll;
    private long lastFrameNanos;
    private float shownFps;
    private final float[] fpsTrace = new float[48];
    private int traceHead;
    private long traceSampleAt;
    private SliderRow dragging;
    private Row hoverRow;
    private long hoverSince;
    private int[] secTop = new int[0];
    private int contentH;
    private static final Matrix3x2f IDENTITY = new Matrix3x2f();
    private final Mesh[][] meshPool = new Mesh[][]{{new Mesh(), new Mesh(), new Mesh()}, {new Mesh(), new Mesh(), new Mesh()}};
    private int meshSet;
    private Mesh mb;
    private Mesh mt;
    private GuiRenderState rs;
    private ScreenRectangle textScissor;
    private boolean reuse;
    private HashMap<TextKey, GuiTextRenderState> textNow = new HashMap();
    private HashMap<TextKey, GuiTextRenderState> textPrev = new HashMap();
    private GuiItemRenderState[] iconStates;

    public ControlPanelScreen(Screen screen) {
        super((Component)Component.literal((String)"UltraFPS"));
        this.parent = screen;
    }

    protected void init() {
        if (this.sections.isEmpty()) {
            this.build();
        }
        this.layout();
        this.iconStates = null;
    }

    private Options opts() {
        return this.minecraft.options;
    }

    private void build() {
        Section section = this.section("PRESETS", (ItemLike)Items.REDSTONE_TORCH);
        section.rows.add(new PresetRow(this));
        section.rows.add(new InfoRow(this, () -> {
            int n = UltraFpsConfig.preset;
            String string = Presets.differsFromCurrent(n) ? "changed since picked" : "matches";
            return "Selected: " + Presets.NAMES[n] + (Presets.isCustomized(n) ? " (your version)" : " (built-in)") + "  -  " + string;
        }));
        section.rows.add((Row)new ActionRow(this, () -> "Save into " + Presets.NAMES[UltraFpsConfig.preset], "store your current settings in it", "SAVE", () -> Presets.saveCurrent(UltraFpsConfig.preset)).tip("Overwrites the selected preset with everything as it is right now, so picking it later brings these settings back.", Impact.NONE));
        section.rows.add((Row)new ActionRow(this, () -> "Reset " + Presets.NAMES[UltraFpsConfig.preset], "back to the built-in version", "RESET", () -> Presets.reset(UltraFpsConfig.preset)).tip("Forgets your saved version of the selected preset and goes back to UltraFPS's built-in one.", Impact.NONE));
        Section section2 = this.section("CINEMATIC", (ItemLike)Items.AMETHYST_SHARD);
        section2.rows.add(this.modToggle("Motion blur", "smooth smear when you turn", "motionBlur", "When you turn, the world smears smoothly in the direction of the turn, like a real camera. Looks the same at any fps. Only runs while you're turning, so standing still costs nothing.", Impact.COSTS_LOW));
        section2.rows.add(this.modToggle("Bloom", "glow around bright things", "bloom", "Bright light like torches, lava, the sun and glowing blocks softly bleeds into its surroundings.", Impact.COSTS_HIGH));
        section2.rows.add(this.modToggle("Vivid colors", "richer, punchier image", "vividColors", "A colour grade on the world: livelier colours, a touch more contrast and a soft vignette. The HUD is not affected.", Impact.COSTS_LOW));
        Section section3 = this.section("VIDEO", (ItemLike)Items.SPYGLASS);
        section3.rows.add(new RestartRow(this));
        section3.rows.add((Row)this.optSlider("Render distance", "chunks", (OptionInstance<Integer>)this.opts().renderDistance(), ControlPanelScreen.range(2, 32, 1), n -> n + " chunks", false).tip("How far the world is drawn. The single biggest fps setting in the game.", Impact.COSTS_HIGH));
        section3.rows.add((Row)this.optSlider("Simulation distance", "chunks ticked", (OptionInstance<Integer>)this.opts().simulationDistance(), ControlPanelScreen.range(5, 32, 1), n -> n + " chunks", false).tip("How far mobs, crops and redstone keep running in singleplayer. Mostly costs CPU in your own worlds.", Impact.COSTS_LOW));
        section3.rows.add((Row)this.optSlider("Max FPS", "far right = unlimited", (OptionInstance<Integer>)this.opts().framerateLimit(), ControlPanelScreen.range(10, 260, 10), n -> n >= 260 ? "UNLIMITED" : n + " fps", true).tip("Caps the frame rate. Capping at your monitor's refresh (240) runs cooler and smoother; unlimited gives the lowest input delay.", Impact.NONE));
        section3.rows.add((Row)this.optToggle("VSync", "caps fps to your monitor", (OptionInstance<Boolean>)this.opts().enableVsync()).tip("Syncs frames to your monitor to stop tearing, but caps fps and adds input delay.", Impact.COSTS_HIGH));
        section3.rows.add((Row)this.optCycle("Clouds", "off / fast / fancy", this.opts().cloudStatus(), CloudStatus.values()).tip("Fancy clouds are 3D and cost the most; off is free.", Impact.COSTS_MID));
        section3.rows.add((Row)this.optSlider("Cloud distance", "chunks", (OptionInstance<Integer>)this.opts().cloudRange(), ControlPanelScreen.range(2, 128, 2), n -> n + " chunks", true).tip("How far clouds are drawn when clouds are on.", Impact.COSTS_LOW));
        section3.rows.add((Row)this.optToggle("Fancy leaves", "see-through leaves", (OptionInstance<Boolean>)this.opts().cutoutLeaves()).tip("See-through leaves with every leaf face drawn. Big cost in forests and jungles.", Impact.COSTS_MID));
        section3.rows.add((Row)this.optToggle("Smooth lighting", "soft shadows on blocks", (OptionInstance<Boolean>)this.opts().ambientOcclusion()).tip("Soft shading in corners and under overhangs. Mostly slows chunk loading, small fps cost.", Impact.COSTS_LOW));
        section3.rows.add((Row)this.optSlider("Biome blend", "color smoothing", (OptionInstance<Integer>)this.opts().biomeBlendRadius(), ControlPanelScreen.range(0, 7, 1), n -> n == 0 ? "OFF" : n * 2 + 1 + "x" + (n * 2 + 1), false).tip("Smooths grass, leaf and water colours between biomes. Higher makes chunks load slower.", Impact.COSTS_LOW));
        section3.rows.add((Row)this.optSlider("Mipmaps", "texture smoothing far away", (OptionInstance<Integer>)this.opts().mipmapLevels(), ControlPanelScreen.range(0, 4, 1), n -> n == 0 ? "OFF" : "level " + n, false).tip("Smooths textures in the distance so they don't shimmer. Basically free on a modern GPU.", Impact.NONE));
        section3.rows.add((Row)this.optSlider("Anisotropic filter", "sharper far textures", (OptionInstance<Integer>)this.opts().maxAnisotropyBit(), ControlPanelScreen.range(1, 3, 1), n -> (1 << n) + "x", false).tip("Keeps ground textures sharp at steep angles. Cheap on a strong GPU.", Impact.COSTS_LOW));
        section3.rows.add((Row)this.optToggle("Improved transparency", "better glass/water layering", (OptionInstance<Boolean>)this.opts().improvedTransparency()).tip("Correctly layers glass, water and particles behind each other. Extra render passes every frame.", Impact.COSTS_HIGH));
        section3.rows.add((Row)this.optDoubleSlider("Chunk fade-in", "new chunks fade in", (OptionInstance<Double>)this.opts().chunkSectionFadeInTime(), 0, 200, 5, n -> n == 0 ? "OFF" : String.format("%.2fs", (double)n / 100.0), 100.0).tip("New chunks fade in instead of popping in. Purely visual.", Impact.COSTS_LOW));
        section3.rows.add((Row)this.optDoubleSlider("Entity distance", "how far mobs render", (OptionInstance<Double>)this.opts().entityDistanceScaling(), 50, 500, 25, n -> n + "%", 100.0).tip("How far away mobs and items are drawn. Higher costs more in busy areas.", Impact.COSTS_MID));
        section3.rows.add((Row)this.optToggle("Entity shadows", "blob under mobs", (OptionInstance<Boolean>)this.opts().entityShadows()).tip("The round shadow under mobs and items.", Impact.COSTS_LOW));
        section3.rows.add((Row)this.optCycle("Particles", "vanilla particle level", this.opts().particles(), ParticleStatus.values()).tip("How many particles the game spawns. UltraFPS's particle cap (World) limits them further.", Impact.COSTS_MID));
        section3.rows.add((Row)this.optSlider("Weather radius", "how far rain falls", (OptionInstance<Integer>)this.opts().weatherRadius(), ControlPanelScreen.range(3, 10, 1), n -> n + " blocks", true).tip("How far around you rain and snow are drawn.", Impact.COSTS_LOW));
        section3.rows.add((Row)this.optCycle("Graphics API", "restart needed", this.opts().preferredGraphicsBackend(), PreferredGraphicsApi.values()).tip("Vulkan is usually a bit faster on your PC. Changing this needs a restart.", Impact.NONE));
        Section section4 = this.section("WORLD", (ItemLike)Items.GRASS_BLOCK);
        section4.rows.add(this.modToggle("No weather", "rain, snow, splashes", "hideWeather", "Stops drawing rain and snow and skips rain splash particles. It still rains in game; you just don't see it.", Impact.SAVES_MID));
        section4.rows.add(this.modToggle("Simple sky", "no stars or sunset glow", "simpleSky", "Skips stars and the sunrise/sunset glow. Sky colour, sun and moon stay.", Impact.SAVES_LOW));
        section4.rows.add(this.modToggle("No sun & moon", "plain sky", "hideSunMoon", "Hides the sun and moon for a plain sky.", Impact.SAVES_LOW));
        section4.rows.add(this.modToggle("No fog", "open air only", "noFog", "Removes distance fog in open air so you see the true edge of your render distance. Water, lava, blindness and darkness fog stay.", Impact.SAVES_LOW));
        section4.rows.add(this.modToggle("Fullbright", "see in the dark", "fullbright", "Lights everything up like night vision. No resource pack needed.", Impact.NONE));
        section4.rows.add(this.modSlider("Particle cap", "most alive at once", "particleCap", ControlPanelScreen.withAll(ControlPanelScreen.range(0, 1024, 64)), ControlPanelScreen::fmtCount, "The most particles allowed at once. NONE removes all particles, ALL is vanilla (thousands). Big help in fights and farms.", Impact.COSTS_MID));
        Section section5 = this.section("ENTITIES", (ItemLike)Items.ARMOR_STAND);
        section5.rows.add(this.modToggle("Flat items", "lie flat, spin like a frisbee", "flatItems", "Dropped items lie flat and spin sideways while flying, so from above you always see the picture. When they land they stop and stay put. Blocks spin normally, then sit on the floor.", Impact.NONE));
        section5.rows.add(this.modToggle("Single item model", "stacks draw one item", "singleItemModels", "A dropped stack draws one item instead of a pile of up to five.", Impact.SAVES_LOW));
        section5.rows.add(this.modToggle("No fire on mobs", "burning mobs/players", "hideEntityFire", "Doesn't draw the flames on burning mobs and players.", Impact.SAVES_LOW));
        section5.rows.add(this.modToggle("No glow outlines", "spectral arrow / glowing", "hideGlowOutlines", "Turns off the outline from the Glowing effect. Saves a full-screen pass but hides that info in PvP.", Impact.SAVES_MID));
        section5.rows.add(this.modToggle("No enchant glint", "items and armor", "hideGlint", "Removes the purple shimmer. Every enchanted item and armour piece is drawn one extra time with it on.", Impact.SAVES_LOW));
        section5.rows.add(this.modSlider("Mobs", "players never hidden", "mobDistance", ControlPanelScreen.withAll(ControlPanelScreen.range(0, 128, 8)), ControlPanelScreen::fmtDist, "Mobs farther than this aren't drawn. Players, bosses and big mobs always show.", Impact.COSTS_MID));
        section5.rows.add(this.modSlider("Dropped items", "and xp orbs", "droppedItemDistance", ControlPanelScreen.withAll(ControlPanelScreen.range(0, 64, 4)), ControlPanelScreen::fmtDist, "Dropped items and XP orbs farther than this aren't drawn. Great around farms.", Impact.COSTS_MID));
        section5.rows.add(this.modSlider("Frames & stands", "paintings too", "decorationDistance", ControlPanelScreen.withAll(ControlPanelScreen.range(0, 96, 8)), ControlPanelScreen::fmtDist, "Item frames, paintings, armor stands and mannequins farther than this aren't drawn.", Impact.COSTS_LOW));
        Section section6 = this.section("TEXT+BLOCKS", (ItemLike)Items.OAK_SIGN);
        section6.rows.add(this.modSlider("Signs, chests, heads", "block entities", "blockEntityDistance", ControlPanelScreen.withAll(ControlPanelScreen.range(0, 96, 8)), ControlPanelScreen::fmtDist, "Signs, chests, banners, heads and other block entities farther than this aren't drawn. Huge in bases and spawns.", Impact.COSTS_HIGH));
        section6.rows.add(this.modToggle("No beacon beams", "hides beacons' beams", "hideBeaconBeams", "Hides beacons and their beams.", Impact.SAVES_LOW));
        section6.rows.add(this.modSlider("Holograms", "text displays", "textDisplayDistance", ControlPanelScreen.withAll(ControlPanelScreen.range(0, 96, 8)), ControlPanelScreen::fmtDist, "Floating hologram text on servers farther than this isn't drawn. Text is one of the most expensive things to draw.", Impact.COSTS_HIGH));
        section6.rows.add(this.modSlider("Display entities", "block/item displays", "displayDistance", ControlPanelScreen.withAll(ControlPanelScreen.range(0, 128, 8)), ControlPanelScreen::fmtDist, "Block and item display entities (server decorations) farther than this aren't drawn.", Impact.COSTS_MID));
        section6.rows.add(this.modSlider("Mob name tags", "players always show", "nameTagDistance", ControlPanelScreen.withAll(ControlPanelScreen.range(0, 64, 4)), ControlPanelScreen::fmtDist, "Name tags of mobs and holograms farther than this aren't drawn. Player names always show.", Impact.COSTS_MID));
        Section section7 = this.section("EFFECTS", (ItemLike)Items.ENDER_EYE);
        section7.rows.add((Row)this.optSlider("Field of view", "degrees", (OptionInstance<Integer>)this.opts().fov(), ControlPanelScreen.range(30, 110, 1), n -> n + "\u00b0", true).tip("How wide you see. Wider shows more of the world at once, so slightly more to draw.", Impact.COSTS_LOW));
        section7.rows.add((Row)this.optDoubleSlider("FOV effects", "sprint/speed zoom", (OptionInstance<Double>)this.opts().fovEffectScale(), 0, 100, 5, n -> n + "%", 100.0).tip("How much your view zooms when sprinting, flying or with speed.", Impact.NONE));
        section7.rows.add((Row)this.optDoubleSlider("Screen distortion", "nausea / portal wobble", (OptionInstance<Double>)this.opts().screenEffectScale(), 0, 100, 5, n -> n + "%", 100.0).tip("Strength of the nausea and nether portal wobble.", Impact.NONE));
        section7.rows.add((Row)this.optDoubleSlider("Darkness pulse", "warden darkness", (OptionInstance<Double>)this.opts().darknessEffectScale(), 0, 100, 5, n -> n + "%", 100.0).tip("How strongly the Darkness effect pulses.", Impact.NONE));
        section7.rows.add((Row)this.optDoubleSlider("Damage tilt", "camera shake when hit", (OptionInstance<Double>)this.opts().damageTiltStrength(), 0, 100, 5, n -> n + "%", 100.0).tip("How much the camera jolts when you take damage.", Impact.NONE));
        section7.rows.add((Row)this.optToggle("View bobbing", "camera sway when walking", (OptionInstance<Boolean>)this.opts().bobView()).tip("The camera sways as you walk.", Impact.NONE));
        section7.rows.add((Row)this.optToggle("Hide lightning flash", "no sky flash", (OptionInstance<Boolean>)this.opts().hideLightningFlash()).tip("Stops the whole sky flashing white during lightning.", Impact.NONE));
        section7.rows.add((Row)this.optDoubleSlider("Glint speed", "enchant shimmer speed", (OptionInstance<Double>)this.opts().glintSpeed(), 0, 100, 5, n -> n + "%", 100.0).tip("How fast the enchantment shimmer moves.", Impact.NONE));
        section7.rows.add((Row)this.optDoubleSlider("Glint strength", "enchant shimmer", (OptionInstance<Double>)this.opts().glintStrength(), 0, 100, 5, n -> n + "%", 100.0).tip("How visible the enchantment shimmer is.", Impact.NONE));
        section7.rows.add((Row)this.optDoubleSlider("Brightness", "vanilla gamma", (OptionInstance<Double>)this.opts().gamma(), 0, 100, 5, n -> n + "%", 100.0).tip("The vanilla brightness slider. For full brightness use Fullbright in World.", Impact.NONE));
        section7.rows.add((Row)this.optToggle("Vignette", "dark screen edges", (OptionInstance<Boolean>)this.opts().vignette()).tip("Darkens the corners of the screen.", Impact.COSTS_LOW));
        section7.rows.add((Row)this.optSlider("Menu blur", "behind menus", (OptionInstance<Integer>)this.opts().menuBackgroundBlurriness(), ControlPanelScreen.range(0, 10, 1), n -> n == 0 ? "OFF" : Integer.toString(n), true).tip("Blurs the world behind menus and inventories. Costs fps while a menu is open.", Impact.COSTS_MID));
        Section section8 = this.section("HUD+SCREEN", (ItemLike)Items.NAME_TAG);
        section8.rows.add(this.modToggle("No fire overlay", "when you're burning", "hideFireOverlay", "Removes the big flames covering your screen while burning.", Impact.SAVES_LOW));
        section8.rows.add(this.modToggle("No water overlay", "underwater texture", "hideWaterOverlay", "Removes the wavy texture drawn over the screen underwater.", Impact.SAVES_LOW));
        section8.rows.add(this.modToggle("No pumpkin / frost", "full-screen overlays", "hideScreenOverlays", "Removes the carved pumpkin blur and powder snow frost overlays.", Impact.SAVES_LOW));
        section8.rows.add(this.modToggle("Hide boss bars", "top of screen", "hideBossBars", "Hides boss health bars (and the bars servers use for info).", Impact.SAVES_LOW));
        section8.rows.add(this.modToggle("Hide scoreboard", "server sidebar", "hideScoreboard", "Hides the sidebar scoreboard. Lots of text that is redrawn every frame.", Impact.SAVES_MID));
        section8.rows.add(this.modToggle("Hide effect icons", "potion icons top right", "hideEffectIcons", "Hides the potion effect icons in the top right.", Impact.SAVES_LOW));
        section8.rows.add(this.modToggle("Hide item name", "when switching slots", "hideItemName", "Hides the item name that pops up when you switch hotbar slots.", Impact.SAVES_LOW));
        section8.rows.add((Row)new CycleRow(this, "Crosshair", "solid fixes Vulkan", new Object[]{"auto", "solid", "vanilla"}, () -> UltraFpsConfig.crosshairMode, object -> {
            UltraFpsConfig.crosshairMode = (String)object;
            UltraFps.refreshCrosshair();
        }).tip("Vulkan can make the vanilla 'invert' crosshair invisible. Auto uses a solid one on Vulkan.", Impact.NONE));
        section8.rows.add((Row)this.optCycle("Attack indicator", "cooldown display", this.opts().attackIndicator(), AttackIndicatorStatus.values()).tip("Where the attack cooldown shows: under the crosshair, on the hotbar or off.", Impact.NONE));
        Section section9 = this.section("SYSTEM", (ItemLike)Items.COMPARATOR);
        section9.rows.add((Row)new ActionRow(this, () -> "FPS settings", "vsync off, uncapped, no clouds...", "RE-APPLY", () -> {
            UltraFpsConfig.profileApplied = false;
            UltraFps.reapplyProfiles();
        }).tip("Re-applies UltraFPS's basic fps setup: vsync off, unlimited fps, no clouds, fast leaves and more.", Impact.SAVES_HIGH));
        section9.rows.add((Row)new ActionRow(this, () -> "Effects off", "fov, wobble, tilt, bobbing", "RE-APPLY", () -> {
            UltraFpsConfig.effectsProfileApplied = false;
            UltraFps.reapplyProfiles();
        }).tip("Sets FOV effects, screen wobble, darkness pulse, damage tilt and view bobbing to zero.", Impact.NONE));
        section9.rows.add(this.modToggle("Record profile", "90 s, for tuning", "recordProfile", "Records 90 seconds of performance data (ultrafps-profile.jfr) so the next UltraFPS update can target what's slow.", Impact.COSTS_LOW));
        section9.rows.add((Row)this.optCycle("Background FPS", "when tabbed out / afk", this.opts().inactivityFpsLimit(), InactivityFpsLimit.values()).tip("Limits fps while the game is minimised or you're AFK, to save power.", Impact.NONE));
        section9.rows.add((Row)this.optToggle("Exclusive fullscreen", "best for high fps", (OptionInstance<Boolean>)this.opts().exclusiveFullscreen()).tip("True fullscreen. Usually gives the highest fps and lowest delay on Windows.", Impact.SAVES_LOW));
        section9.rows.add(new InfoRow(this, () -> "Pulse " + FabricLoader.getInstance().getModContainer("pulse").map(modContainer -> modContainer.getMetadata().getVersion().getFriendlyString()).orElse("?") + "  |  Sodium " + (FabricLoader.getInstance().isModLoaded("sodium") ? "yes" : "no") + "  |  " + (UltraFps.runningVulkan() ? "Vulkan" : "OpenGL"), true));
    }

    private Section section(String string, ItemLike itemLike) {
        Section section = new Section(string, new ItemStack(itemLike));
        this.sections.add(section);
        return section;
    }

    private ToggleRow modToggle(String string, String string2, String string3, String string4, Impact impact) {
        ToggleRow toggleRow = new ToggleRow(this, string, string2, () -> UltraFpsConfig.getBool(string3), bl -> {
            UltraFpsConfig.setString(string3, Boolean.toString(bl));
            UltraFps.recompute();
        });
        toggleRow.tip(string4, impact);
        return toggleRow;
    }

    private SliderRow modSlider(String string, String string2, String string3, int[] nArray, IntFunction<String> intFunction, String string4, Impact impact) {
        SliderRow sliderRow = new SliderRow(this, string, string2, nArray, () -> UltraFpsConfig.getInt(string3), n -> {
            UltraFpsConfig.setString(string3, Integer.toString(n));
            UltraFps.recompute();
        }, intFunction, true);
        sliderRow.tip(string4, impact);
        return sliderRow;
    }

    private ToggleRow optToggle(String string, String string2, OptionInstance<Boolean> optionInstance) {
        return new ToggleRow(this, string, string2, () -> optionInstance.get(), arg_0 -> optionInstance.set(arg_0));
    }

    private SliderRow optSlider(String string, String string2, OptionInstance<Integer> optionInstance, int[] nArray, IntFunction<String> intFunction, boolean bl) {
        return new SliderRow(this, string, string2, nArray, () -> optionInstance.get(), arg_0 -> optionInstance.set(arg_0), intFunction, bl);
    }

    private SliderRow optDoubleSlider(String string, String string2, OptionInstance<Double> optionInstance, int n2, int n3, int n4, IntFunction<String> intFunction, double d) {
        return new SliderRow(this, string, string2, ControlPanelScreen.range(n2, n3, n4), () -> (int)Math.round((Double)optionInstance.get() * d), n -> optionInstance.set(((double)n / d)), intFunction, true);
    }

    private CycleRow optCycle(String string, String string2, OptionInstance optionInstance, Object[] objectArray) {
        return new CycleRow(this, string, string2, objectArray, () -> optionInstance.get(), object -> optionInstance.set(object));
    }

    private static int[] range(int n, int n2, int n3) {
        int n4 = (n2 - n) / n3 + 1;
        int[] nArray = new int[n4];
        for (int i = 0; i < n4; ++i) {
            nArray[i] = n + i * n3;
        }
        return nArray;
    }

    private static int[] withAll(int[] nArray) {
        int[] nArray2 = Arrays.copyOf(nArray, nArray.length + 1);
        nArray2[nArray.length] = 1000;
        return nArray2;
    }

    private static String fmtDist(int n) {
        return n >= 1000 ? "ALL" : (n == 0 ? "NONE" : n + "m");
    }

    private static String fmtCount(int n) {
        return n >= 1000 ? "ALL" : (n == 0 ? "NONE" : Integer.toString(n));
    }

    public boolean isPauseScreen() {
        return false;
    }

    public void extractBackground(GuiGraphicsExtractor guiGraphicsExtractor, int n, int n2, float f) {
        guiGraphicsExtractor.fill(0, 0, this.width, this.height, -1728053248);
    }

    public boolean keyPressed(KeyEvent keyEvent) {
        if (keyEvent.key() == UltraFpsConfig.menuKey) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyEvent);
    }

    public void onClose() {
        if (this.dragging != null) {
            this.dragging.commit();
        }
        UltraFps.recompute();
        UltraFpsConfig.save();
        this.minecraft.options.save();
        this.minecraft.gui.setScreen(this.parent);
    }

    private int panelW() {
        return Math.min(460, this.width - 16);
    }

    private int panelH() {
        return Math.min(272, this.height - 16);
    }

    private int panelX() {
        return (this.width - this.panelW()) / 2;
    }

    private int panelY() {
        return (this.height - this.panelH()) / 2;
    }

    private int headerH() {
        return 36;
    }

    private int sideW() {
        return 108;
    }

    private int contentX() {
        return this.panelX() + this.sideW() + 6;
    }

    private int viewTop() {
        return this.panelY() + this.headerH() + 4;
    }

    private int viewBottom() {
        return this.panelY() + this.panelH() - 19;
    }

    private int contentR() {
        return this.panelX() + this.panelW() - 14;
    }

    private int catY(int n) {
        return this.panelY() + this.headerH() + 9 + n * 22;
    }

    private void layout() {
        int n = this.sections.size();
        if (this.secTop.length != n + 1) {
            this.secTop = new int[n + 1];
        }
        int n2 = 4;
        for (int i = 0; i < n; ++i) {
            this.secTop[i] = n2;
            n2 += 24;
            for (Row row : this.sections.get((int)i).rows) {
                n2 += row.height();
            }
        }
        this.secTop[n] = n2;
        this.contentH = n2 + 8;
    }

    private int sectionTop(int n) {
        return this.secTop[n];
    }

    private int contentHeight() {
        return this.contentH;
    }

    private int maxScroll() {
        return Math.max(0, this.contentHeight() - (this.viewBottom() - this.viewTop()));
    }

    private int currentSection() {
        int n = Math.round(this.scroll) + 6;
        int n2 = 0;
        for (int i = 0; i < this.sections.size(); ++i) {
            if (this.sectionTop(i) > n) continue;
            n2 = i;
        }
        if (Math.round(this.scroll) >= this.maxScroll() - 2) {
            n2 = this.sections.size() - 1;
        }
        return n2;
    }

    private void beginFrame(GuiGraphicsExtractor guiGraphicsExtractor) {
        this.rs = ((GuiGraphicsExtractorAccessor)guiGraphicsExtractor).ultrafps$renderState();
        this.reuse = this.minecraft.gui.overlay() == null;
        HashMap<TextKey, GuiTextRenderState> hashMap = this.textPrev;
        this.textPrev = this.textNow;
        this.textNow = hashMap;
        this.textNow.clear();
        if (!this.reuse) {
            this.textPrev.clear();
            this.iconStates = null;
        }
        this.meshSet ^= 1;
        this.mb = this.meshPool[this.meshSet][0];
        this.mt = this.meshPool[this.meshSet][1];
        this.textScissor = null;
    }

    private void txt(String string, int n, int n2, int n3) {
        this.addText(string, n, n2, n3, 1.0f);
    }

    private void txt(FormattedCharSequence formattedCharSequence, int n, int n2, int n3) {
        this.addText(formattedCharSequence, n, n2, n3, 1.0f);
    }

    private void txtScaled(String string, int n, int n2, float f, int n3) {
        this.addText(string, n, n2, n3, f);
    }

    private void addText(Object object, int n, int n2, int n3, float f) {
        if (n3 >>> 24 == 0) {
            return;
        }
        TextKey textKey = new TextKey(object, n, n2, n3, f, this.textScissor);
        GuiTextRenderState guiTextRenderState = null;
        if (this.reuse && (guiTextRenderState = this.textPrev.get(textKey)) == null) {
            guiTextRenderState = this.textNow.get(textKey);
        }
        if (guiTextRenderState == null) {
            FormattedCharSequence formattedCharSequence;
            String string;
            if (object instanceof String) {
                string = (String)object;
                formattedCharSequence = Language.getInstance().getVisualOrder(FormattedText.of((String)string));
            } else {
                formattedCharSequence = (FormattedCharSequence)object;
            }
            if (f == 1.0f) {
                guiTextRenderState = new GuiTextRenderState(this.font, formattedCharSequence, (Matrix3x2fc)IDENTITY, n, n2, n3, 0, false, false, this.textScissor);
            } else {
                Matrix3x2f matrix = new Matrix3x2f().translate((float)n, (float)n2).scale(f);
                guiTextRenderState = new GuiTextRenderState(this.font, formattedCharSequence, (Matrix3x2fc)matrix, 0, 0, n3, 0, false, false, this.textScissor);
            }
        }
        if (this.reuse) {
            this.textNow.put(textKey, guiTextRenderState);
        }
        this.rs.addText(guiTextRenderState);
    }

    private void icon(int n, ItemStack itemStack, int n2, int n3) {
        GuiItemRenderState guiItemRenderState;
        if (this.iconStates == null || this.iconStates.length != this.sections.size()) {
            this.iconStates = new GuiItemRenderState[this.sections.size()];
        }
        if ((guiItemRenderState = this.iconStates[n]) == null || guiItemRenderState.x() != n2 || guiItemRenderState.y() != n3) {
            TrackingItemStackRenderState trackingItemStackRenderState = new TrackingItemStackRenderState();
            this.minecraft.getItemModelResolver().updateForTopItem((ItemStackRenderState)trackingItemStackRenderState, itemStack, ItemDisplayContext.GUI, (Level)this.minecraft.level, (ItemOwner)this.minecraft.player, 0);
            guiItemRenderState = new GuiItemRenderState(new Matrix3x2f(), trackingItemStackRenderState, n2, n3, null);
            this.iconStates[n] = this.reuse ? guiItemRenderState : null;
        }
        this.rs.addItem(guiItemRenderState);
    }

    public void extractRenderState(GuiGraphicsExtractor guiGraphicsExtractor, int n, int n2, float f) {
        float f2 = this.frameDelta();
        this.scroll += (this.targetScroll - this.scroll) * Math.min(1.0f, f2 * 14.0f);
        if (Math.abs(this.targetScroll - this.scroll) < 0.3f) {
            this.scroll = this.targetScroll;
        }
        super.extractRenderState(guiGraphicsExtractor, n, n2, f);
        this.beginFrame(guiGraphicsExtractor);
        this.layout();
        int n3 = this.panelX();
        int n4 = this.panelY();
        int n5 = this.panelW();
        int n6 = this.panelH();
        long l = System.currentTimeMillis();
        this.mb.begin(n3, n4, n3 + n5, n4 + n6);
        this.rs.addGuiElement((GuiElementRenderState)this.mb);
        this.mt.begin(n3, n4, n3 + n5, n4 + n6);
        this.drawHousing(n3, n4, n5, n6);
        this.drawHeader(n3, n4, n5, l);
        int n7 = this.currentSection();
        this.drawSidebar(n, n2, n7);
        Row row = this.drawContent(n, n2, l, f2, n7);
        this.drawFooter(n3, n4, n5, n6);
        if (this.mt.size() > 0) {
            this.rs.addGuiElement((GuiElementRenderState)this.mt);
        }
        if (row != this.hoverRow) {
            this.hoverRow = row;
            this.hoverSince = l;
        }
        if (this.hoverRow != null && this.hoverRow.info != null && this.dragging == null && l - this.hoverSince > 350L) {
            guiGraphicsExtractor.nextStratum();
            this.drawTooltip(this.meshPool[this.meshSet][2], this.hoverRow, n, n2);
        }
    }

    private float frameDelta() {
        long l;
        long l2 = System.nanoTime();
        float f = this.lastFrameNanos == 0L ? 0.0f : (float)(l2 - this.lastFrameNanos) / 1.0E9f;
        this.lastFrameNanos = l2;
        if (f > 0.0f) {
            float f2 = 1.0f / f;
            this.shownFps += (f2 - this.shownFps) * 0.1f;
        }
        if ((l = l2 / 1000000L) - this.traceSampleAt >= 33L) {
            this.traceSampleAt = l;
            this.fpsTrace[this.traceHead] = this.shownFps;
            this.traceHead = (this.traceHead + 1) % 48;
        }
        return Math.min(f, 0.1f);
    }

    private void drawHousing(int n, int n2, int n3, int n4) {
        int n5;
        int n6;
        int n7;
        Mesh mesh = this.mb;
        ControlPanelScreen.notchedBox(mesh, n, n2, n + n3, n2 + n4, -11184291);
        mesh.grad(n + 1, n2 + 1, n + n3 - 1, n2 + n4 - 1, -1447188, -6381402);
        for (n7 = 0; n7 < 6; ++n7) {
            n6 = n2 + 3 + n7 * 6;
            mesh.fill(n + 1, n6, n + n3 - 1, n6 + 1, n7 % 2 == 0 ? 0x10FFFFFF : 0x8000000);
        }
        mesh.fill(n + 1, n2 + 1, n + n3 - 1, n2 + 2, 0x66FFFFFF);
        n7 = n + 5;
        n6 = n2 + this.headerH();
        int n8 = n + n3 - 5;
        int n9 = n2 + n4 - 17;
        mesh.fill(n7 - 1, n6 - 1, n8 + 1, n9 + 1, -11184291);
        mesh.fill(n7, n6, n8, n9, -200405230);
        mesh.fill(n7, n6, n8, n6 + 1, -16777216);
        for (n5 = n7 + 32; n5 < n8; n5 += 32) {
            mesh.fill(n5, n6 + 1, n5 + 1, n9 - 1, 0xDFFFFFF);
        }
        for (n5 = n6 + 32; n5 < n9; n5 += 32) {
            mesh.fill(n7 + 1, n5, n8 - 1, n5 + 1, 0xDFFFFFF);
        }
        ControlPanelScreen.rivet(mesh, n + 4, n2 + 4);
        ControlPanelScreen.rivet(mesh, n + n3 - 7, n2 + 4);
        ControlPanelScreen.rivet(mesh, n + 4, n2 + n4 - 7);
        ControlPanelScreen.rivet(mesh, n + n3 - 7, n2 + n4 - 7);
    }

    private void drawHeader(int n, int n2, int n3, long l) {
        Mesh mesh = this.mb;
        int n4 = this.headerH();
        mesh.fill(n + 5, n2 + n4 - 2, n + n3 - 5, n2 + n4 - 1, -11923444);
        int n5 = (int)(l / 6L % (long)(n3 + 40)) - 20;
        mesh.fill(Math.max(n + 5, n + n5), n2 + n4 - 2, Math.min(n + n3 - 5, n + n5 + 18), n2 + n4 - 1, -54497);
        this.txtScaled("FPS", n + 12, n2 + 7, 2.0f, -2939109);
        int n6 = this.font.width("FPS");
        this.txtScaled("BOOST", n + 12 + (n6 + 1) * 2, n2 + 7, 2.0f, -14474200);
        this.txt("pulse  \u2022  redstone fps panel", n + 12, n2 + 25, -10789533);
        int n7 = 96;
        int n8 = 18;
        int n9 = n + n3 - 16 - n7;
        int n10 = n2 + 8;
        int n11 = this.minecraft.getFps();
        String string = Integer.toString(n11);
        int n12 = this.font.width(string) * 2;
        int n13 = n9 - 10 - this.font.width("fps") - 3 - n12;
        int n14 = n2 + 10;
        int n15 = n13 - 8;
        int n16 = n2 + 5;
        int n17 = n + n3 - 10;
        int n18 = n2 + n4 - 6;
        mesh.fill(n15 - 1, n16 - 1, n17 + 1, n18 + 1, -11184291);
        mesh.fill(n15, n16, n17, n18, -16316406);
        for (int i = 0; i < 48; ++i) {
            float f = this.fpsTrace[(this.traceHead + i) % 48];
            int n19 = Math.min(n8, Math.round((float)n8 * Math.min(1.0f, f / 3000.0f)));
            if (n19 <= 0) continue;
            int n20 = n9 + i * 2;
            mesh.grad(n20, n10 + n8 - n19, n20 + 2, n10 + n8, -54497, 822029087);
        }
        mesh.fill(n9, n10 + n8 - n8 / 3, n9 + n7, n10 + n8 - n8 / 3 + 1, 0x1EFFFFFF);
        if (n11 >= 1000) {
            this.shineFps(string, n13, n14, n12, n11 >= 2000 ? -8392449 : -7536786, l);
        } else {
            this.txtScaled(string, n13, n14, 2.0f, n11 >= 240 ? -15770 : -54497);
        }
        this.txt("fps", n13 + n12 + 3, n14 + 8, -10857396);
    }

    private void shineFps(String string, int n, int n2, int n3, int n4, long l) {
        int n5 = 16;
        float f = 0.5f + 0.5f * (float)Math.sin((double)l / 260.0);
        int n6 = n4 & 0xFFFFFF;
        this.mb.fill(n - 3, n2 - 2, n + n3 + 3, n2 + n5, Math.round(20.0f + 24.0f * f) << 24 | n6);
        int n7 = string.length();
        float f2 = (float)(l % 1400L) / 1400.0f * (float)(n7 + 4) - 2.0f;
        int n8 = 0;
        for (int i = 0; i < n7; ++i) {
            String string2 = String.valueOf(string.charAt(i));
            float f3 = Math.max(0.0f, 1.0f - Math.abs((float)i - f2) / 1.6f);
            float f4 = (float)Math.round(f3 * 6.0f) / 6.0f;
            this.txtScaled(string2, n + n8 * 2, n2, 2.0f, ControlPanelScreen.mix(n4, -1, f4 * 0.85f));
            n8 += this.font.width(string2);
        }
        long l2 = l / 140L;
        for (int i = 0; i < 3; ++i) {
            long l3 = l2 * 1103515245L + (long)i * 12345L & Integer.MAX_VALUE;
            if ((l / 35L + (long)(i * 3)) % 4L == 0L) continue;
            int n9 = n - 3 + (int)(l3 % (long)(n3 + 6));
            int n10 = n2 - 2 + (int)(l3 / 97L % (long)(n5 + 2));
            this.mt.fill(n9, n10, n9 + 1, n10 + 1, -1);
        }
    }

    private void drawSidebar(int n, int n2, int n3) {
        Mesh mesh = this.mb;
        int n4 = this.panelX() + 12;
        int n5 = n4 + 8;
        int n6 = this.catY(0) + 8;
        int n7 = this.catY(this.sections.size() - 1) + 8;
        mesh.fill(n5, n6, n5 + 2, n7, -11923444);
        mesh.fill(n5, n6, n5 + 2, this.catY(n3) + 8, -54497);
        for (int i = 0; i < this.sections.size(); ++i) {
            Section section = this.sections.get(i);
            int n8 = this.catY(i);
            boolean bl = i == n3;
            boolean bl2 = this.catHit(i, n, n2);
            int n9 = n4 - 4;
            int n10 = this.panelX() + this.sideW() + 2;
            if (bl) {
                mesh.fill(n9 - 1, n8 - 3, n10 + 1, n8 + 19, -11184291);
                mesh.grad(n9, n8 - 2, n10, n8 + 18, -1447188, -3618355);
                mesh.fill(n10 + 1, n8 + 7, this.contentX() + 4, n8 + 9, -54497);
                mesh.fill(n10 - 6, n8 + 7, n10 - 3, n8 + 10, -54497);
            } else if (bl2) {
                mesh.fill(n9, n8 - 2, n10, n8 + 18, -14408149);
            }
            this.icon(i, section.icon, n4, n8);
            this.txt(section.name, n4 + 22, n8 + 4, bl ? -14474200 : (bl2 ? -1186086 : -7699850));
        }
    }

    private boolean catHit(int n, double d, double d2) {
        int n2 = this.catY(n);
        return d >= (double)(this.panelX() + 6) && d < (double)(this.panelX() + this.sideW() + 4) && d2 >= (double)(n2 - 2) && d2 < (double)(n2 + 18);
    }

    private Row drawContent(int n, int n2, long l, float f, int n3) {
        int n4;
        int n5;
        int n6;
        int n7 = this.contentX();
        int n8 = this.contentR();
        int n9 = n7 + 3;
        int n10 = this.viewTop();
        int n11 = this.viewBottom();
        int n12 = n10 - Math.round(this.scroll);
        Row row = null;
        boolean bl = n2 >= n10 && n2 < n11 && n >= n7 && n < n8;
        this.mb.clip(n7 - 2, n10, n8 + 6, n11);
        this.mt.clip(n7 - 2, n10, n8 + 6, n11);
        this.textScissor = new ScreenRectangle(n7 - 2, n10, n8 + 8 - n7, n11 - n10);
        int n13 = Math.max(n10, n12 + 4);
        int n14 = Math.min(n11, n12 + this.contentHeight() - 8);
        this.mb.fill(n9 - 1, n13, n9 + 3, n14, 1090464543);
        this.mb.fill(n9, n13, n9 + 2, n14, -54497);
        int n15 = 90;
        int n16 = (int)(l / 7L % (long)n15);
        for (n6 = n12 + 4 + n16; n6 < n14; n6 += n15) {
            if (n6 + 8 < n13) continue;
            this.mb.fill(n9, Math.max(n13, n6), n9 + 2, Math.min(n14, n6 + 8), -16208);
        }
        n6 = n12 + 4;
        for (n5 = 0; n5 < this.sections.size(); ++n5) {
            Section section = this.sections.get(n5);
            if (n6 + 24 >= n10 && n6 <= n11) {
                this.drawSectionHeader(section, n7, n6, n8, n9, n5 == n3);
            }
            n6 += 24;
            for (Row row2 : section.rows) {
                n4 = row2.height();
                if (n4 > 0 && n6 + n4 >= n10 && n6 <= n11) {
                    boolean bl2;
                    boolean bl3 = bl2 = bl && n2 >= n6 - 3 && n2 < n6 + n4 - 5;
                    if (bl2) {
                        row = row2;
                        if (row2.clickable()) {
                            this.mb.fill(n7 + 8, n6 - 3, n8, n6 + n4 - 5, 0xFFFFFFF);
                        }
                    }
                    row2.draw(n7, n6, n8, n, n2, bl2 && row2.clickable(), l, n9, f);
                }
                n6 += n4;
            }
        }
        this.mb.noClip();
        this.mt.noClip();
        this.textScissor = null;
        n5 = this.maxScroll();
        if (n5 > 0) {
            int n17 = n8 + 3;
            this.mb.fill(n17, n10, n17 + 3, n11, -15066336);
            int n18 = n11 - n10;
            int n19 = Math.max(14, n18 * n18 / (n18 + n5));
            n4 = n10 + Math.round((float)(n18 - n19) * this.scroll / (float)n5);
            this.mb.grad(n17, n4, n17 + 3, n4 + n19, -1447188, -6381402);
        }
        return row;
    }

    private void drawSectionHeader(Section section, int n, int n2, int n3, int n4, boolean bl) {
        Mesh mesh = this.mb;
        int n5 = n + 14;
        mesh.fill(n5 - 1, n2 + 3, n3 + 1, n2 + 19, -11184291);
        mesh.grad(n5, n2 + 4, n3, n2 + 18, bl ? -1447188 : -7434090, bl ? -3618355 : -9539466);
        mesh.fill(n4 + 2, n2 + 10, n5 - 1, n2 + 12, -54497);
        ControlPanelScreen.repeater(mesh, n4 - 4, n2 + 5, true);
        this.txt(section.name, n5 + 8, n2 + 7, -14474200);
        mesh.fill(n3 - 10, n2 + 9, n3 - 5, n2 + 13, bl ? -54497 : -10872300);
    }

    private void drawFooter(int n, int n2, int n3, int n4) {
        int n5 = n2 + n4 - 12;
        this.txt("RSHIFT / ESC close  -  hover for info", n + 12, n5, -10789533);
        String string = "changes apply live";
        this.txt(string, n + n3 - 12 - this.font.width(string), n5, -10789533);
    }

    private void drawTooltip(Mesh mesh, Row row, int n, int n2) {
        int n3;
        Object object;
        int n4 = 200;
        if (row.lines == null) {
            row.lines = this.font.split((FormattedText)Component.literal((String)row.info), n4);
        }
        List<FormattedCharSequence> list = row.lines;
        String string = row.title();
        Impact impact = row.impact;
        if (impact == null || impact.level == 0) {
            object = "FPS: no effect";
            n3 = -6644574;
        } else {
            String string2 = impact.level == 3 ? "big" : (impact.level == 2 ? "medium" : "small");
            String string3 = row instanceof SliderRow ? "higher" : "ON";
            Object object2 = object = impact.costs ? "FPS: " + (String)string3 + " costs a " + string2 + " amount" : "FPS: " + (String)string3 + " saves a " + string2 + " amount";
            n3 = impact.costs ? (impact.level == 3 ? -42422 : (impact.level == 2 ? -23222 : -11654)) : (impact.level == 3 ? -10682518 : (impact.level == 2 ? -7536786 : -4655712));
        }
        int n5 = Math.max(this.font.width(string), this.font.width((String)object) + 18);
        for (FormattedCharSequence formattedCharSequence : list) {
            n5 = Math.max(n5, this.font.width(formattedCharSequence));
        }
        int n6 = 20 + list.size() * 10 + 14;
        int n7 = n + 12;
        int n8 = n2 + 10;
        if (n7 + (n5 += 12) > this.width - 4) {
            n7 = n - 12 - n5;
        }
        if (n8 + n6 > this.height - 4) {
            n8 = this.height - 4 - n6;
        }
        mesh.begin(n7 - 1, n8 - 1, n7 + n5 + 1, n8 + n6 + 1);
        this.rs.addGuiElement((GuiElementRenderState)mesh);
        mesh.fill(n7 - 1, n8 - 1, n7 + n5 + 1, n8 + n6 + 1, -11184291);
        mesh.grad(n7, n8, n7 + n5, n8 + n6, -232775130, -233564904);
        mesh.fill(n7, n8, n7 + n5, n8 + 1, 0x55FFFFFF);
        this.txt(string, n7 + 6, n8 + 5, -1186086);
        int n9 = n8 + 18;
        for (FormattedCharSequence formattedCharSequence : list) {
            this.txt(formattedCharSequence, n7 + 6, n9, -7699850);
            n9 += 10;
        }
        int n10 = impact == null ? 0 : impact.level;
        for (int i = 0; i < 3; ++i) {
            int n11 = n7 + 6 + i * 5;
            mesh.fill(n11, n9 + 3, n11 + 4, n9 + 7, i < n10 ? n3 : -12960960);
        }
        this.txt((String)object, n7 + 24, n9 + 1, n3);
    }

    public boolean mouseClicked(MouseButtonEvent mouseButtonEvent, boolean bl) {
        double d = mouseButtonEvent.x();
        double d2 = mouseButtonEvent.y();
        this.layout();
        if (mouseButtonEvent.button() == 1) {
            int n;
            for (n = 0; n < this.sections.size(); ++n) {
                if (!this.catHit(n, d, d2)) continue;
                this.targetScroll = Math.min(this.maxScroll(), this.sectionTop(n));
                this.dragging = null;
                this.click(0.9f);
                return true;
            }
            if (d2 >= (double)this.viewTop() && d2 < (double)this.viewBottom() && d >= (double)this.contentX() && d < (double)this.contentR()) {
                n = this.viewTop() - Math.round(this.scroll) + 4;
                for (Section section : this.sections) {
                    n += 24;
                    for (Row row : section.rows) {
                        int n2 = row.height();
                        if (n2 > 0 && d2 >= (double)(n - 3) && d2 < (double)(n + n2 - 5)) {
                            if (row instanceof SliderRow) {
                                SliderRow sliderRow = (SliderRow)row;
                                if (sliderRow.overTrack(d, this.contentX(), this.contentR())) {
                                    this.dragging = sliderRow;
                                    sliderRow.setFromMouse(d, this.contentX(), this.contentR());
                                }
                            } else {
                                row.click(d, d2, this.contentX(), n, this.contentR());
                            }
                            return true;
                        }
                        n += n2;
                    }
                }
            }
        }
        return super.mouseClicked(mouseButtonEvent, bl);
    }

    public boolean mouseDragged(MouseButtonEvent mouseButtonEvent, double d, double d2) {
        if (this.dragging != null) {
            this.dragging.setFromMouse(mouseButtonEvent.x(), this.contentX(), this.contentR());
            return true;
        }
        return super.mouseDragged(mouseButtonEvent, d, d2);
    }

    public boolean mouseReleased(MouseButtonEvent mouseButtonEvent) {
        if (this.dragging != null) {
            this.dragging.commit();
            this.dragging = null;
            UltraFps.recompute();
            this.click(1.4f);
            return true;
        }
        return super.mouseReleased(mouseButtonEvent);
    }

    public boolean mouseScrolled(double d, double d2, double d3, double d4) {
        if (d4 == 0.0) {
            return super.mouseScrolled(d, d2, d3, d4);
        }
        this.layout();
        if (d < (double)(this.panelX() + this.sideW() + 4)) {
            int n = this.currentSection();
            int n2 = Math.max(0, Math.min(this.sections.size() - 1, n + (d4 > 0.0 ? -1 : 1)));
            this.targetScroll = Math.min(this.maxScroll(), this.sectionTop(n2));
        } else {
            this.targetScroll = Math.max(0.0f, Math.min((float)this.maxScroll(), this.targetScroll - (float)d4 * 26.0f));
        }
        return true;
    }

    private void click(float f) {
        this.minecraft.getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)SoundEvents.LEVER_CLICK, (float)f, (float)0.25f));
    }

    private static void rivet(Mesh mesh, int n, int n2) {
        mesh.fill(n, n2, n + 3, n2 + 3, -11184291);
        mesh.fill(n, n2, n + 1, n2 + 1, -592137);
    }

    private static void ironButton(Mesh mesh, int n, int n2, int n3, int n4, boolean bl) {
        mesh.fill(n, n2, n3, n4, -11184291);
        mesh.grad(n + 1, n2 + 1, n3 - 1, n4 - 1, bl ? -723466 : -1447188, bl ? -3618355 : -6381402);
    }

    private static void notchedBox(Mesh mesh, int n, int n2, int n3, int n4, int n5) {
        mesh.fill(n + 1, n2, n3 - 1, n4, n5);
        mesh.fill(n, n2 + 1, n + 1, n4 - 1, n5);
        mesh.fill(n3 - 1, n2 + 1, n3, n4 - 1, n5);
    }

    private static void lamp(Mesh mesh, int n, int n2, float f) {
        if (f > 0.02f) {
            mesh.fill(n - 3, n2 - 3, n + 15, n2 + 15, Math.round(48.0f * f) << 24 | 0xFFA040);
        }
        mesh.fill(n, n2, n + 12, n2 + 12, -16448506);
        mesh.fill(n + 1, n2 + 1, n + 11, n2 + 11, ControlPanelScreen.mix(-12965603, -4954849, f));
        mesh.fill(n + 3, n2 + 3, n + 9, n2 + 9, ControlPanelScreen.mix(-12965603, -679364, f));
        mesh.fill(n + 5, n2 + 5, n + 7, n2 + 7, ControlPanelScreen.mix(-14214381, -7261, f));
    }

    private static void repeater(Mesh mesh, int n, int n2, boolean bl) {
        mesh.fill(n, n2, n + 12, n2 + 12, -16448506);
        mesh.fill(n + 1, n2 + 1, n + 11, n2 + 11, -7435642);
        mesh.fill(n + 1, n2 + 5, n + 11, n2 + 7, bl ? -2611686 : -10869216);
        int n3 = bl ? -42438 : -9819614;
        mesh.fill(n + 3, n2 + 2, n + 5, n2 + 4, n3);
        mesh.fill(n + 7, n2 + 8, n + 9, n2 + 10, n3);
    }

    private static int mix(int n, int n2, float f) {
        f = Math.max(0.0f, Math.min(1.0f, f));
        int n3 = n >>> 24;
        int n4 = n >> 16 & 0xFF;
        int n5 = n >> 8 & 0xFF;
        int n6 = n & 0xFF;
        int n7 = n2 >>> 24;
        int n8 = n2 >> 16 & 0xFF;
        int n9 = n2 >> 8 & 0xFF;
        int n10 = n2 & 0xFF;
        return Math.round((float)n3 + (float)(n7 - n3) * f) << 24 | Math.round((float)n4 + (float)(n8 - n4) * f) << 16 | Math.round((float)n5 + (float)(n9 - n5) * f) << 8 | Math.round((float)n6 + (float)(n10 - n6) * f);
    }

    private static String pretty(Object object) {
        String string;
        if (object instanceof Enum) {
            Enum enum_ = (Enum)object;
            string = enum_.name();
        } else {
            string = String.valueOf(object);
        }
        String string2 = string;
        return string2.replace('_', ' ').toUpperCase(Locale.ROOT);
    }

    private int rowYFor(Row row) {
        int n = this.viewTop() - Math.round(this.scroll) + 4;
        for (Section section : this.sections) {
            n += 24;
            for (Row row2 : section.rows) {
                if (row2 == row) {
                    return n;
                }
                n += row2.height();
            }
        }
        return n;
    }

    private static final class Section {
        final String name;
        final ItemStack icon;
        final List<Row> rows = new ArrayList<Row>();

        Section(String string, ItemStack itemStack) {
            this.name = string;
            this.icon = itemStack;
        }
    }

    private final class PresetRow
    extends Row {
        private static final int MAX_SPARKS = 48;
        final float[] sx;
        final float[] sy;
        final float[] vx;
        final float[] vy;
        final float[] life;
        final boolean[] gold;
        float spawnAcc;
        long appliedAt;
        final Random rnd;
        final /* synthetic */ ControlPanelScreen this$0;

        PresetRow(ControlPanelScreen controlPanelScreen) {
            ControlPanelScreen controlPanelScreen2 = controlPanelScreen;
            Objects.requireNonNull(controlPanelScreen2);
            this.this$0 = controlPanelScreen2;
            super(controlPanelScreen, "Preset", "");
            this.sx = new float[48];
            this.sy = new float[48];
            this.vx = new float[48];
            this.vy = new float[48];
            this.life = new float[48];
            this.gold = new boolean[48];
            this.rnd = new Random();
            this.info = "Pick how the game should balance looks and speed. MAX: everything on plus motion blur, bloom and vivid colours (capped at 240 fps). ULTRA: everything off for the most fps.";
            this.impact = Impact.SAVES_HIGH;
        }

        @Override
        String title() {
            return "Presets";
        }

        @Override
        int height() {
            return 64;
        }

        int nodeX(int n, int n2, int n3) {
            int n4 = n2 + 34;
            int n5 = n3 - 34;
            return n4 + Math.round((float)n / 4.0f * (float)(n5 - n4));
        }

        @Override
        void draw(int n, int n2, int n3, int n4, int n5, boolean bl, long l, int n6, float f) {
            int n7;
            int n8;
            int n9;
            int n10;
            int n11 = UltraFpsConfig.preset;
            int n12 = n2 + 20;
            this.this$0.txt("< BEST LOOKS", n + 16, n2, -7699850);
            String string = "MOST FPS >";
            this.this$0.txt(string, n3 - 6 - this.this$0.font.width(string), n2, -7699850);
            this.this$0.mb.fill(n6 + 2, n12, this.nodeX(0, n, n3), n12 + 2, -54497);
            this.this$0.mb.fill(this.nodeX(0, n, n3), n12, this.nodeX(4, n, n3), n12 + 2, -11923444);
            this.this$0.mb.fill(this.nodeX(0, n, n3), n12, this.nodeX(n11, n, n3), n12 + 2, -54497);
            float f2 = Math.max(0.0f, 1.0f - (float)(l - this.appliedAt) / 700.0f);
            for (int i = 0; i < 5; ++i) {
                n10 = this.nodeX(i, n, n3);
                n9 = i == n11 ? 1 : 0;
                int n13 = n8 = Math.abs(n4 - n10) <= 12 && n5 >= n2 + 8 && n5 < n2 + 48 ? 1 : 0;
                if (i == 0) {
                    this.goldLamp(n10 - 6, n12 - 5, n9 != 0, l, f2);
                } else if (i == 4) {
                    this.whiteLamp(n10 - 6, n12 - 5, n9 != 0, l, f2);
                } else {
                    ControlPanelScreen.lamp(this.this$0.mb, n10 - 6, n12 - 5, n9 != 0 ? 1.0f : 0.0f);
                }
                String string2 = Presets.NAMES[i];
                n7 = n9 != 0 ? (i == 0 ? -10134 : (i == 4 ? -1 : -15770)) : (n8 != 0 ? -1186086 : -10857396);
                this.this$0.txt(string2, n10 - this.this$0.font.width(string2) / 2, n12 + 13, n7);
                if (!Presets.isCustomized(i)) continue;
                this.this$0.txt("*", n10 + this.this$0.font.width(string2) / 2 + 1, n12 + 13, -15770);
            }
            this.this$0.txt("click a lamp to switch  -  * = your saved version", n + 16, n12 + 27, -10857396);
            float f3 = (new float[]{7.0f, 3.0f, 6.0f, 11.0f, 26.0f})[n11];
            this.spawnAcc += f3 * f;
            n10 = this.nodeX(n11, n, n3);
            n9 = n12 + 1;
            while (this.spawnAcc >= 1.0f) {
                this.spawnAcc -= 1.0f;
                this.spawn(n10, n9, n11 == 0, n11 == 4 ? 1.6f : 1.0f);
            }
            for (n8 = 0; n8 < 48; ++n8) {
                if (this.life[n8] <= 0.0f) continue;
                int n14 = n8;
                this.life[n14] = this.life[n14] - f;
                int n15 = n8;
                this.vy[n15] = this.vy[n15] + 60.0f * f;
                int n16 = n8;
                this.sx[n16] = this.sx[n16] + this.vx[n8] * f;
                int n17 = n8;
                this.sy[n17] = this.sy[n17] + this.vy[n8] * f;
                if (this.life[n8] <= 0.0f) continue;
                int n18 = Math.round(255.0f * Math.min(1.0f, this.life[n8] * 2.5f));
                n7 = this.gold[n8] ? n18 << 24 | 0xFFD86A : n18 << 24 | 0xFFFFFF;
                int n19 = n + Math.round(this.sx[n8]);
                int n20 = n2 + Math.round(this.sy[n8]);
                this.this$0.mt.fill(n19, n20, n19 + 1, n20 + 1, n7);
            }
        }

        private void spawn(int n, int n2, boolean bl, float f) {
            for (int i = 0; i < 48; ++i) {
                if (this.life[i] > 0.0f) continue;
                float f2 = (float)((double)this.rnd.nextFloat() * Math.PI * 2.0);
                float f3 = (20.0f + this.rnd.nextFloat() * 40.0f) * f;
                int n3 = this.this$0.contentX();
                boolean bl2 = false;
                this.sx[i] = (float)(n - n3) + (this.rnd.nextFloat() - 0.5f) * 6.0f;
                this.sy[i] = (float)(n2 - this.this$0.rowYFor(this)) + (this.rnd.nextFloat() - 0.5f) * 6.0f;
                this.vx[i] = (float)Math.cos(f2) * f3;
                this.vy[i] = (float)Math.sin(f2) * f3 - 30.0f * f;
                this.life[i] = 0.35f + this.rnd.nextFloat() * 0.45f;
                this.gold[i] = bl;
                return;
            }
        }

        private void goldLamp(int n, int n2, boolean bl, long l, float f) {
            float f2 = 0.5f + 0.5f * (float)Math.sin((double)l / 220.0);
            if (bl) {
                int n3 = Math.round(64.0f + 48.0f * f2 + 96.0f * f);
                this.this$0.mb.fill(n - 9, n2 - 9, n + 21, n2 + 21, n3 / 3 << 24 | 0xFFC03A);
                this.this$0.mb.fill(n - 5, n2 - 5, n + 17, n2 + 17, n3 / 2 << 24 | 0xFFD24A);
                this.this$0.mb.fill(n - 2, n2 - 2, n + 14, n2 + 14, Math.min(255, n3) << 24 | 0xFFE070);
            }
            this.this$0.mb.fill(n, n2, n + 12, n2 + 12, -16448506);
            this.this$0.mb.fill(n + 1, n2 + 1, n + 11, n2 + 11, bl ? -2055650 : -9810406);
            this.this$0.mb.fill(n + 3, n2 + 3, n + 9, n2 + 9, bl ? -11702 : -7706078);
            this.this$0.mb.fill(n + 5, n2 + 5, n + 7, n2 + 7, bl ? -1056 : -5600710);
        }

        private void whiteLamp(int n, int n2, boolean bl, long l, float f) {
            float f2 = 0.7f + 0.3f * (float)Math.sin((double)l / 70.0) * (float)Math.sin((double)l / 31.0);
            if (bl) {
                int n3 = Math.round(80.0f + 64.0f * f2 + 96.0f * f);
                this.this$0.mb.fill(n - 12, n2 - 12, n + 24, n2 + 24, n3 / 4 << 24 | 0xDFF4FF);
                this.this$0.mb.fill(n - 7, n2 - 7, n + 19, n2 + 19, n3 / 2 << 24 | 0xEFF9FF);
                this.this$0.mb.fill(n - 3, n2 - 3, n + 15, n2 + 15, Math.min(255, n3) << 24 | 0xFFFFFF);
                this.this$0.mb.fill(n + 5, n2 - 16, n + 7, n2 + 28, n3 / 3 << 24 | 0xFFFFFF);
                this.this$0.mb.fill(n - 16, n2 + 5, n + 28, n2 + 7, n3 / 3 << 24 | 0xFFFFFF);
            }
            this.this$0.mb.fill(n, n2, n + 12, n2 + 12, -16448506);
            this.this$0.mb.fill(n + 1, n2 + 1, n + 11, n2 + 11, bl ? -2560257 : -11905696);
            this.this$0.mb.fill(n + 3, n2 + 3, n + 9, n2 + 9, bl ? -722177 : -10063234);
            this.this$0.mb.fill(n + 5, n2 + 5, n + 7, n2 + 7, -1);
        }

        @Override
        void click(double d, double d2, int n, int n2, int n3) {
            for (int i = 0; i < 5; ++i) {
                if (!(Math.abs(d - (double)this.nodeX(i, n, n3)) <= 14.0)) continue;
                Presets.apply(i);
                this.appliedAt = System.currentTimeMillis();
                int n4 = this.nodeX(i, n, n3);
                int n5 = n2 + 21;
                for (int j = 0; j < 14; ++j) {
                    this.spawn(n4, n5, i == 0, 1.8f);
                }
                this.this$0.minecraft.getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)SoundEvents.LEVER_CLICK, (float)(0.6f + (float)i * 0.1f), (float)0.3f));
                return;
            }
        }
    }

    private final class InfoRow
    extends Row {
        final Supplier<String> text;
        final boolean fixed;
        String cached;
        final /* synthetic */ ControlPanelScreen this$0;

        InfoRow(ControlPanelScreen controlPanelScreen, Supplier<String> supplier) {
            this(controlPanelScreen, supplier, false);
        }

        InfoRow(ControlPanelScreen controlPanelScreen, Supplier<String> supplier, boolean bl) {
            ControlPanelScreen controlPanelScreen2 = controlPanelScreen;
            Objects.requireNonNull(controlPanelScreen2);
            this.this$0 = controlPanelScreen2;
            super(controlPanelScreen, "", "");
            this.text = supplier;
            this.fixed = bl;
            this.info = null;
        }

        @Override
        int height() {
            return 14;
        }

        @Override
        boolean clickable() {
            return false;
        }

        @Override
        void draw(int n, int n2, int n3, int n4, int n5, boolean bl, long l, int n6, float f) {
            String string = this.fixed ? (this.cached != null ? this.cached : (this.cached = this.text.get())) : this.text.get();
            this.this$0.txt(string, n + 16, n2 + 1, -7699850);
        }
    }

    private final class ActionRow
    extends Row {
        final Supplier<String> dynLabel;
        final String button;
        final Runnable action;
        long flashUntil;
        final /* synthetic */ ControlPanelScreen this$0;

        ActionRow(ControlPanelScreen controlPanelScreen, Supplier<String> supplier, String string, String string2, Runnable runnable) {
            ControlPanelScreen controlPanelScreen2 = controlPanelScreen;
            Objects.requireNonNull(controlPanelScreen2);
            this.this$0 = controlPanelScreen2;
            super(controlPanelScreen, "", string);
            this.dynLabel = supplier;
            this.button = string2;
            this.action = runnable;
        }

        @Override
        String title() {
            return this.dynLabel.get();
        }

        @Override
        void draw(int n, int n2, int n3, int n4, int n5, boolean bl, long l, int n6, float f) {
            int n7 = n + 16;
            boolean bl2 = l < this.flashUntil;
            this.this$0.mb.fill(n6 + 2, n2 + 7, n7, n2 + 9, bl2 ? -54497 : -11923444);
            ControlPanelScreen.lamp(this.this$0.mb, n7, n2 + 2, bl2 ? 1.0f : 0.0f);
            this.labels(this.dynLabel.get(), n7 + 20, n2, bl);
            String string = bl2 ? "DONE" : this.button;
            int n8 = this.this$0.font.width(string) + 12;
            int n9 = n3 - 6 - n8;
            ControlPanelScreen.ironButton(this.this$0.mb, n9, n2 + 1, n9 + n8, n2 + 16, bl);
            this.this$0.txt(string, n9 + 6, n2 + 5, bl2 ? -14779862 : -14474200);
        }

        @Override
        void click(double d, double d2, int n, int n2, int n3) {
            this.action.run();
            this.flashUntil = System.currentTimeMillis() + 1200L;
            this.this$0.minecraft.getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)SoundEvents.STONE_BUTTON_CLICK_ON, (float)1.0f, (float)0.3f));
        }
    }

    private static enum Impact {
        NONE(0, false),
        SAVES_LOW(1, false),
        SAVES_MID(2, false),
        SAVES_HIGH(3, false),
        COSTS_LOW(1, true),
        COSTS_MID(2, true),
        COSTS_HIGH(3, true);

        final int level;
        final boolean costs;

        private Impact(int n2, boolean bl) {
            this.level = n2;
            this.costs = bl;
        }
    }

    private abstract class Row {
        final String label;
        final String desc;
        String info;
        Impact impact;
        List<FormattedCharSequence> lines;
        final /* synthetic */ ControlPanelScreen this$0;

        Row(ControlPanelScreen controlPanelScreen, String string, String string2) {
            ControlPanelScreen controlPanelScreen2 = controlPanelScreen;
            Objects.requireNonNull(controlPanelScreen2);
            this.this$0 = controlPanelScreen2;
            this.impact = Impact.NONE;
            this.label = string;
            this.desc = string2;
        }

        <T extends Row> T tip(String string, Impact impact) {
            this.info = string;
            this.impact = impact;
            return (T)this;
        }

        String title() {
            return this.label;
        }

        int height() {
            return 26;
        }

        boolean clickable() {
            return true;
        }

        abstract void draw(int var1, int var2, int var3, int var4, int var5, boolean var6, long var7, int var9, float var10);

        void click(double d, double d2, int n, int n2, int n3) {
        }

        void labels(String string, int n, int n2, boolean bl) {
            this.this$0.txt(string, n, n2, bl ? -1 : -1186086);
            this.this$0.txt(this.desc, n, n2 + 10, -7699850);
        }
    }

    private final class ToggleRow
    extends Row {
        final BooleanSupplier get;
        final Consumer<Boolean> set;
        float anim;
        final /* synthetic */ ControlPanelScreen this$0;

        ToggleRow(ControlPanelScreen controlPanelScreen, String string, String string2, BooleanSupplier booleanSupplier, Consumer<Boolean> consumer) {
            ControlPanelScreen controlPanelScreen2 = controlPanelScreen;
            Objects.requireNonNull(controlPanelScreen2);
            this.this$0 = controlPanelScreen2;
            super(controlPanelScreen, string, string2);
            this.anim = -1.0f;
            this.get = booleanSupplier;
            this.set = consumer;
        }

        @Override
        void draw(int n, int n2, int n3, int n4, int n5, boolean bl, long l, int n6, float f) {
            boolean bl2 = this.get.getAsBoolean();
            if (this.anim < 0.0f) {
                this.anim = bl2 ? 1.0f : 0.0f;
            }
            this.anim += ((bl2 ? 1.0f : 0.0f) - this.anim) * Math.min(1.0f, f * 12.0f);
            int n7 = n + 16;
            int n8 = n2 + 2;
            this.this$0.mb.fill(n6 + 2, n8 + 5, n7, n8 + 7, bl2 ? -54497 : -11923444);
            ControlPanelScreen.lamp(this.this$0.mb, n7, n8, this.anim);
            this.labels(this.label, n7 + 20, n2, bl);
            String string = bl2 ? "ON" : "OFF";
            this.this$0.txt(string, n3 - 6 - this.this$0.font.width(string), n2 + 5, bl2 ? -15770 : -10857396);
        }

        @Override
        void click(double d, double d2, int n, int n2, int n3) {
            boolean bl = !this.get.getAsBoolean();
            this.set.accept(bl);
            this.this$0.click(bl ? 0.6f : 0.5f);
        }
    }

    private final class RestartRow
    extends Row {
        final /* synthetic */ ControlPanelScreen this$0;

        RestartRow(ControlPanelScreen controlPanelScreen) {
            ControlPanelScreen controlPanelScreen2 = controlPanelScreen;
            Objects.requireNonNull(controlPanelScreen2);
            this.this$0 = controlPanelScreen2;
            super(controlPanelScreen, "", "");
            this.info = null;
        }

        @Override
        int height() {
            return UltraFps.rendererRestartPending() ? 16 : 0;
        }

        @Override
        boolean clickable() {
            return false;
        }

        @Override
        void draw(int n, int n2, int n3, int n4, int n5, boolean bl, long l, int n6, float f) {
            String string = ((ControlPanelScreen)this.this$0).minecraft.options.preferredGraphicsBackend().get() == PreferredGraphicsApi.VULKAN ? "Vulkan" : "OpenGL";
            boolean bl2 = l / 500L % 2L == 0L;
            this.this$0.mb.fill(n + 16, n2 + 1, n + 20, n2 + 9, bl2 ? -54497 : -8777204);
            this.this$0.txt("Restart Minecraft to switch the renderer to " + string, n + 24, n2 + 1, -38310);
        }
    }

    private final class SliderRow
    extends Row {
        final int[] values;
        final IntSupplier get;
        final IntConsumer set;
        final IntFunction<String> fmt;
        final boolean live;
        int pending;
        final /* synthetic */ ControlPanelScreen this$0;

        SliderRow(ControlPanelScreen controlPanelScreen, String string, String string2, int[] nArray, IntSupplier intSupplier, IntConsumer intConsumer, IntFunction<String> intFunction, boolean bl) {
            ControlPanelScreen controlPanelScreen2 = controlPanelScreen;
            Objects.requireNonNull(controlPanelScreen2);
            this.this$0 = controlPanelScreen2;
            super(controlPanelScreen, string, string2);
            this.pending = -1;
            this.values = nArray;
            this.get = intSupplier;
            this.set = intConsumer;
            this.fmt = intFunction;
            this.live = bl;
        }

        int trackX(int n) {
            return n + 36;
        }

        int trackR(int n) {
            return n - 64;
        }

        boolean overTrack(double d, int n, int n2) {
            return d >= (double)(this.trackX(n) - 6) && d <= (double)(this.trackR(n2) + 6);
        }

        int currentIndex() {
            if (this.pending >= 0) {
                return this.pending;
            }
            int n = this.get.getAsInt();
            int n2 = 0;
            for (int i = 0; i < this.values.length; ++i) {
                if (Math.abs(this.values[i] - n) >= Math.abs(this.values[n2] - n)) continue;
                n2 = i;
            }
            return n2;
        }

        void setFromMouse(double d, int n, int n2) {
            double d2 = (d - (double)this.trackX(n)) / Math.max(1.0, (double)(this.trackR(n2) - this.trackX(n)));
            d2 = Math.max(0.0, Math.min(1.0, d2));
            int n3 = (int)Math.round(d2 * (double)(this.values.length - 1));
            if (this.live) {
                if (this.values[n3] != this.get.getAsInt()) {
                    this.set.accept(this.values[n3]);
                    UltraFps.recompute();
                }
            } else {
                this.pending = n3;
            }
        }

        void commit() {
            if (this.pending >= 0) {
                if (this.values[this.pending] != this.get.getAsInt()) {
                    this.set.accept(this.values[this.pending]);
                }
                this.pending = -1;
            }
        }

        @Override
        void draw(int n, int n2, int n3, int n4, int n5, boolean bl, long l, int n6, float f) {
            int n7;
            int n8 = this.currentIndex();
            int n9 = this.values[n8];
            boolean bl2 = n8 > 0;
            int n10 = this.trackX(n);
            int n11 = this.trackR(n3);
            int n12 = n + 16;
            int n13 = n2 + 2;
            this.this$0.mb.fill(n6 + 2, n13 + 6, n12, n13 + 8, bl2 ? -54497 : -11923444);
            ControlPanelScreen.repeater(this.this$0.mb, n12, n13, bl2);
            this.this$0.txt(this.label, n10, n2, bl ? -1 : -1186086);
            if (!this.desc.isEmpty()) {
                this.this$0.txt(this.desc, n10 + this.this$0.font.width(this.label) + 6, n2, -10857396);
            }
            int n14 = n2 + 13;
            this.this$0.mb.fill(n10, n14, n11, n14 + 4, -15988211);
            int n15 = this.values.length - 1;
            int n16 = n10 + (n15 == 0 ? 0 : Math.round((float)n8 / (float)n15 * (float)(n11 - n10)));
            if (bl2) {
                this.this$0.mb.fill(n10, n14 + 1, n16, n14 + 3, -54497);
            }
            int n17 = Math.max(1, (n15 + 11) / 12);
            for (int i = 0; i <= n15; i += n17) {
                n7 = n10 + Math.round((float)i / (float)n15 * (float)(n11 - n10));
                this.this$0.mb.fill(n7, n14 + 4, n7 + 1, n14 + 6, i <= n8 ? -8775150 : -14015448);
            }
            this.this$0.mb.fill(n16 - 3, n14 - 4, n16 + 3, n14 + 8, -11184291);
            this.this$0.mb.grad(n16 - 2, n14 - 3, n16 + 2, n14 + 7, -1447188, -6381402);
            this.this$0.mb.fill(n16 - 1, n14 - 2, n16 + 1, n14, bl2 ? -50646 : -9819614);
            String string = this.fmt.apply(n9);
            n7 = n8 == 0 ? -10857396 : (n8 == n15 ? -7536786 : -15770);
            this.this$0.txt(string, n3 - 6 - this.this$0.font.width(string), n2 + 8, n7);
            if (this.pending >= 0) {
                this.this$0.txt("release to apply", n10, n2 + 18, -10857396);
            }
        }
    }

    private final class CycleRow
    extends Row {
        final Object[] values;
        final Supplier<?> get;
        final Consumer<Object> set;
        final /* synthetic */ ControlPanelScreen this$0;

        CycleRow(ControlPanelScreen controlPanelScreen, String string, String string2, Object[] objectArray, Supplier<?> supplier, Consumer<Object> consumer) {
            ControlPanelScreen controlPanelScreen2 = controlPanelScreen;
            Objects.requireNonNull(controlPanelScreen2);
            this.this$0 = controlPanelScreen2;
            super(controlPanelScreen, string, string2);
            this.values = objectArray;
            this.get = supplier;
            this.set = consumer;
        }

        int index() {
            Object obj = this.get.get();
            for (int i = 0; i < this.values.length; ++i) {
                if (!this.values[i].equals(obj)) continue;
                return i;
            }
            return 0;
        }

        @Override
        void draw(int n, int n2, int n3, int n4, int n5, boolean bl, long l, int n6, float f) {
            int n7;
            int n8 = this.index();
            int n9 = n + 16;
            this.this$0.mb.fill(n6 + 2, n2 + 7, n9, n2 + 9, -54497);
            int n10 = Math.max(2, 12 / this.values.length);
            for (int i = 0; i < this.values.length; ++i) {
                n7 = n9 + i * (n10 + 1);
                this.this$0.mb.fill(n7, n2 + 2, n7 + n10 + 1, n2 + 14, i == n8 ? -42438 : -12969450);
            }
            this.labels(this.label, n9 + 20, n2, bl);
            String string = ControlPanelScreen.pretty(this.values[n8]);
            n7 = this.this$0.font.width(string) + 10;
            int n11 = n3 - 6 - n7;
            ControlPanelScreen.ironButton(this.this$0.mb, n11, n2 + 1, n11 + n7, n2 + 15, bl);
            this.this$0.txt(string, n11 + 5, n2 + 4, -14474200);
        }

        @Override
        void click(double d, double d2, int n, int n2, int n3) {
            this.set.accept(this.values[(this.index() + 1) % this.values.length]);
            this.this$0.click(1.0f);
        }
    }

    private record TextKey(Object text, int x, int y, int color, float scale, ScreenRectangle scissor) {
    }
}

