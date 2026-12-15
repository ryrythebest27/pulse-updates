/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.platform.InputConstants
 *  com.mojang.blaze3d.platform.InputConstants$Type
 *  net.fabricmc.loader.api.FabricLoader
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.GuiGraphicsExtractor
 *  org.apache.logging.log4j.LogManager
 *  org.apache.logging.log4j.Logger
 */
package ultrafps.pulse;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ultrafps.pulse.HudModule;
import ultrafps.pulse.Module;
import ultrafps.pulse.Setting;
import ultrafps.pulse.Track;
import ultrafps.pulse.gfx.Colors;
import ultrafps.pulse.gfx.Draw;
import ultrafps.pulse.gfx.Projector;
import ultrafps.pulse.mods.CameraMods;
import ultrafps.pulse.mods.CombatHuds;
import ultrafps.pulse.mods.EspMods;
import ultrafps.pulse.mods.FpsBoost;
import ultrafps.pulse.mods.InfoHuds;
import ultrafps.pulse.mods.PlayerHuds;
import ultrafps.pulse.mods.PvpMods;
import ultrafps.pulse.mods.SurvivalMods;
import ultrafps.pulse.mods.WorldLabels;
import ultrafps.pulse.screen.HudEditorScreen;

public final class Pulse {
    public static final Logger LOG = LogManager.getLogger((String)"Pulse");
    public static final String NAME = "Pulse";
    public static final List<Module> MODULES = new ArrayList<Module>();
    public static final List<HudModule> HUDS = new ArrayList<HudModule>();
    public static final List<Overlay> OVERLAYS = new ArrayList<Overlay>();
    private static final Map<String, Module> BY_ID = new LinkedHashMap<String, Module>();
    private static final Draw HUD_DRAW = new Draw();
    private static boolean dirty;
    private static long dirtySince;
    private static boolean loaded;
    private static final boolean[] mouseDown;
    private static final List<Toast> TOASTS;
    public static final Map<String, String> EXTRA;

    private Pulse() {
    }

    public static void init() {
        if (loaded) {
            return;
        }
        loaded = true;
        FpsBoost.register();
        InfoHuds.register();
        PlayerHuds.register();
        CombatHuds.register();
        CameraMods.register();
        PvpMods.register();
        SurvivalMods.register();
        WorldLabels.register();
        EspMods.register();
        Pulse.load();
        LOG.info("Pulse ready: {} mods", (Object)MODULES.size());
    }

    public static <T extends Module> T add(T t) {
        Object object;
        MODULES.add(t);
        BY_ID.put(t.id, t);
        if (t instanceof HudModule) {
            object = (HudModule)t;
            HUDS.add((HudModule)object);
        }
        if (t instanceof Overlay) {
            object = (Overlay)((Object)t);
            OVERLAYS.add((Overlay)object);
        }
        return t;
    }

    public static Module byId(String string) {
        return BY_ID.get(string);
    }

    public static void fail(Module module, Throwable throwable) {
        if (module.failed) {
            return;
        }
        module.failed = true;
        LOG.error("Pulse mod '{}' hit an error and was switched off for this session", (Object)module.name, (Object)throwable);
        Pulse.toast(module.name + " had an error - turned off", false);
    }

    public static void toast(String string, boolean bl) {
        TOASTS.removeIf(toast -> toast.text.equals(string));
        TOASTS.add(new Toast(string, bl, System.currentTimeMillis()));
        if (TOASTS.size() > 4) {
            TOASTS.remove(0);
        }
    }

    public static void tick(Minecraft minecraft) {
        if (!loaded) {
            return;
        }
        Track.tick(minecraft);
        for (Module module : MODULES) {
            if (!module.active()) continue;
            try {
                module.tick(minecraft);
            }
            catch (Throwable throwable) {
                Pulse.fail(module, throwable);
            }
        }
        if (dirty && System.currentTimeMillis() - dirtySince > 2000L) {
            Pulse.save();
        }
    }

    public static void frame(Minecraft minecraft) {
        if (!loaded) {
            return;
        }
        for (Module module : MODULES) {
            if (!module.active()) continue;
            try {
                module.frame(minecraft);
            }
            catch (Throwable throwable) {
                Pulse.fail(module, throwable);
            }
        }
    }

    public static void renderHud(GuiGraphicsExtractor guiGraphicsExtractor, Minecraft minecraft) {
        if (!loaded || minecraft.gui.screen() instanceof HudEditorScreen) {
            return;
        }
        if (minecraft.gui.hud.isHidden() || CameraMods.screenshotHidingHud()) {
            return;
        }
        float f = guiGraphicsExtractor.guiWidth();
        float f2 = guiGraphicsExtractor.guiHeight();
        Draw draw = HUD_DRAW;
        draw.begin(guiGraphicsExtractor, 0, 0, (int)f, (int)f2);
        Projector.begin(minecraft);
        if (minecraft.level != null) {
            for (Overlay overlay : OVERLAYS) {
                Module module = (Module)((Object)overlay);
                if (!module.active()) continue;
                try {
                    draw.origin(0.0f, 0.0f, 1.0f);
                    overlay.overlay(draw, minecraft, f, f2);
                }
                catch (Throwable throwable) {
                    Pulse.fail(module, throwable);
                }
            }
        }
        if (!minecraft.debugEntries.isOverlayVisible()) {
            Pulse.drawHuds(draw, minecraft, false, f, f2);
        }
        draw.origin(0.0f, 0.0f, 1.0f);
        Pulse.drawToasts(draw, f);
        draw.end();
    }

    public static void drawHuds(Draw draw, Minecraft minecraft, boolean bl, float f, float f2) {
        for (HudModule hudModule : HUDS) {
            if (!hudModule.active()) continue;
            try {
                if (!bl && (minecraft.player == null || !hudModule.shouldShow(minecraft, false))) continue;
                draw.origin(0.0f, 0.0f, 1.0f);
                hudModule.layout(draw, minecraft, bl);
                draw.origin(hudModule.screenX(f), hudModule.screenY(f2), hudModule.scale.f());
                hudModule.draw(draw, minecraft, bl);
            }
            catch (Throwable throwable) {
                Pulse.fail(hudModule, throwable);
            }
        }
        draw.origin(0.0f, 0.0f, 1.0f);
    }

    public static void drawToastsOnly(Draw draw, float f) {
        Pulse.drawToasts(draw, f);
    }

    private static void drawToasts(Draw draw, float f) {
        long l = System.currentTimeMillis();
        TOASTS.removeIf(toast -> l - toast.at > 2200L);
        float f2 = 6.0f;
        for (Toast toast2 : TOASTS) {
            float f3 = (float)(l - toast2.at) / 2200.0f;
            float f4 = f3 < 0.08f ? f3 / 0.08f : (f3 > 0.8f ? (1.0f - f3) / 0.2f : 1.0f);
            int n = draw.width(toast2.text) + 16;
            float f5 = (f - (float)n) / 2.0f;
            draw.fill(f5, f2, f5 + (float)n, f2 + 15.0f, Colors.alpha(-535555050, f4));
            draw.fill(f5, f2 + 14.0f, f5 + (float)n, f2 + 15.0f, Colors.alpha(toast2.good ? -1890790 : -11923959, f4));
            draw.fill(f5 + 4.0f, f2 + 5.0f, f5 + 8.0f, f2 + 9.0f, Colors.alpha(toast2.good ? -50402 : -11184290, f4));
            draw.text(toast2.text, f5 + 12.0f, f2 + 4.0f, Colors.alpha(-986894, Math.max(0.05f, f4)), false);
            f2 += 18.0f;
        }
    }

    public static void onKey(Minecraft minecraft, int n, int n2) {
        if (!loaded || n2 != 1 || minecraft.gui.screen() != null) {
            return;
        }
        Pulse.dispatchPress(minecraft, n);
    }

    public static void onMouseButton(Minecraft minecraft, int n, int n2) {
        if (!loaded) {
            return;
        }
        if (n >= 0 && n < mouseDown.length) {
            boolean bl = Pulse.mouseDown[n] = n2 == 1;
        }
        if (n2 == 1 && minecraft.gui.screen() == null) {
            Track.click(n);
            Pulse.dispatchPress(minecraft, 1000 + n);
        }
    }

    private static void dispatchPress(Minecraft minecraft, int n) {
        for (Module module : MODULES) {
            if (module.failed) continue;
            try {
                if (module.usesKey() && module.key.v == n && n != -1) {
                    module.onKey(minecraft);
                }
                if (!module.active()) continue;
                module.onAnyKey(minecraft, n);
            }
            catch (Throwable throwable) {
                Pulse.fail(module, throwable);
            }
        }
    }

    public static boolean isDown(int n) {
        Minecraft minecraft = Minecraft.getInstance();
        if (n == -1 || minecraft.gui.screen() != null) {
            return false;
        }
        if (n >= 1000) {
            int n2 = n - 1000;
            return n2 >= 0 && n2 < mouseDown.length && mouseDown[n2];
        }
        return InputConstants.isKeyDown((int)n);
    }

    public static String keyName(int n) {
        if (n == -1) {
            return "NONE";
        }
        if (n >= 1000) {
            int n2 = n - 1000;
            return switch (n2) {
                case 1 -> "LMB";
                case 2 -> "MMB";
                case 3 -> "RMB";
                default -> "MOUSE " + n2;
            };
        }
        try {
            return InputConstants.Type.KEYBOARD.getOrCreate(n).getDisplayName().getString().toUpperCase(Locale.ROOT);
        }
        catch (Throwable throwable) {
            return "KEY " + n;
        }
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("pulse.properties");
    }

    public static void markDirty() {
        if (!dirty) {
            dirtySince = System.currentTimeMillis();
        }
        dirty = true;
    }

    public static void load() {
        Object object;
        Properties properties = new Properties();
        Path path = Pulse.file();
        if (Files.exists(path, new LinkOption[0])) {
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                properties.load(reader);
            }
            catch (IOException iOException) {
                LOG.warn("Couldn't read {}", (Object)path, (Object)iOException);
            }
        }
        for (Module object2 : MODULES) {
            String string;
            object = object2.id + ".";
            String string2 = properties.getProperty((String)object + "enabled");
            object2.enabled = string2 == null ? object2.defaultEnabled : Boolean.parseBoolean(string2);
            String string3 = properties.getProperty((String)object + "key");
            if (string3 != null) {
                object2.key.load(string3);
            }
            for (Setting setting : object2.settings) {
                string = properties.getProperty((String)object + setting.id);
                if (string == null) continue;
                setting.load(string);
            }
            if (!(object2 instanceof HudModule)) continue;
            HudModule hudModule = (HudModule)object2;
            try {
                String string4 = properties.getProperty((String)object + "x");
                string = properties.getProperty((String)object + "y");
                if (string4 != null) {
                    hudModule.px = Float.parseFloat(string4);
                }
                if (string == null) continue;
                hudModule.py = Float.parseFloat(string);
            }
            catch (NumberFormatException numberFormatException) {}
        }
        EXTRA.clear();
        for (String string : properties.stringPropertyNames()) {
            if (!string.startsWith("data.")) continue;
            EXTRA.put(string.substring(5), properties.getProperty(string));
        }
        for (Module module : MODULES) {
            if (!(module instanceof Persistent)) continue;
            object = (Persistent)((Object)module);
            ((Persistent)object).loadData();
        }
        dirty = false;
    }

    public static void save() {
        if (!loaded) {
            return;
        }
        dirty = false;
        for (Module object22 : MODULES) {
            if (!(object22 instanceof Persistent)) continue;
            Persistent persistent = (Persistent)((Object)object22);
            persistent.saveData();
        }
        Properties properties = new Properties();
        for (Module module : MODULES) {
            String string = module.id + ".";
            properties.setProperty(string + "enabled", Boolean.toString(module.enabled));
            properties.setProperty(string + "key", module.key.save());
            for (Setting setting : module.settings) {
                if (setting instanceof Setting.Action) continue;
                properties.setProperty(string + setting.id, setting.save());
            }
            if (!(module instanceof HudModule)) continue;
            HudModule hudModule = (HudModule)module;
            properties.setProperty(string + "x", Float.toString(hudModule.px));
            properties.setProperty(string + "y", Float.toString(hudModule.py));
        }
        for (Map.Entry<String, String> entry : EXTRA.entrySet()) {
            properties.setProperty("data." + entry.getKey(), entry.getValue());
        }
        Path path = Pulse.file();
        try {
            Files.createDirectories(path.getParent(), new FileAttribute[0]);
            try (BufferedWriter bufferedWriter = Files.newBufferedWriter(path, StandardCharsets.UTF_8, new OpenOption[0]);){
                properties.store(bufferedWriter, "Pulse client settings");
            }
        }
        catch (IOException iOException) {
            LOG.warn("Couldn't save {}", (Object)path, (Object)iOException);
        }
    }

    static {
        mouseDown = new boolean[16];
        TOASTS = new ArrayList<Toast>();
        EXTRA = new TreeMap<String, String>();
    }

    public static interface Overlay {
        public void overlay(Draw var1, Minecraft var2, float var3, float var4);
    }

    private record Toast(String text, boolean good, long at) {
    }

    public static interface Persistent {
        public void loadData();

        public void saveData();
    }
}

