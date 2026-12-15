/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.loader.api.FabricLoader
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.OptionInstance
 *  net.minecraft.client.Options
 */
package ultrafps;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.function.Function;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import ultrafps.UltraFps;
import ultrafps.UltraFpsConfig;

public final class Presets {
    public static final String[] NAMES = new String[]{"MAX", "QUALITY", "BALANCED", "FAST", "ULTRA"};
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("ultrafps-presets.properties");
    public static final String[] MOD_KEYS = new String[]{"hideWeather", "simpleSky", "hideSunMoon", "noFog", "particleCap", "motionBlur", "bloom", "vividColors", "flatItems", "singleItemModels", "hideEntityFire", "hideGlowOutlines", "hideGlint", "mobDistance", "droppedItemDistance", "decorationDistance", "blockEntityDistance", "hideBeaconBeams", "textDisplayDistance", "displayDistance", "nameTagDistance", "hideFireOverlay", "hideWaterOverlay", "hideScreenOverlays"};
    public static final Map<String, Function<Options, OptionInstance<?>>> VANILLA = new LinkedHashMap();
    private static final Map<String, String>[] DEFAULTS;
    private static final Properties custom;
    private static boolean[] customizedCache;
    private static long diffCheckedAt;
    private static int diffPreset;
    private static boolean diffResult;

    private Presets() {
    }

    private static Map<String, String>[] buildDefaults() {
        Map[] mapArray = new Map[5];
        String string = Integer.toString(1000);
        mapArray[0] = Presets.map("hideWeather", "false", "simpleSky", "false", "hideSunMoon", "false", "noFog", "false", "particleCap", string, "motionBlur", "true", "bloom", "true", "vividColors", "true", "flatItems", "false", "singleItemModels", "false", "hideEntityFire", "false", "hideGlowOutlines", "false", "hideGlint", "false", "mobDistance", string, "droppedItemDistance", string, "decorationDistance", string, "blockEntityDistance", string, "hideBeaconBeams", "false", "textDisplayDistance", string, "displayDistance", string, "nameTagDistance", string, "hideFireOverlay", "false", "hideWaterOverlay", "false", "hideScreenOverlays", "false", "framerateLimit", "240", "renderDistance", "32", "cloudStatus", "FANCY", "cloudRange", "128", "cutoutLeaves", "true", "ambientOcclusion", "true", "biomeBlendRadius", "5", "mipmapLevels", "4", "maxAnisotropyBit", "3", "entityShadows", "true", "entityDistanceScaling", "1.5", "particles", "ALL", "chunkSectionFadeInTime", "0.75", "improvedTransparency", "true", "weatherRadius", "10", "vignette", "true", "menuBackgroundBlurriness", "5", "fovEffectScale", "1.0", "screenEffectScale", "1.0", "damageTiltStrength", "1.0", "bobView", "true");
        mapArray[1] = Presets.map("hideWeather", "false", "simpleSky", "false", "hideSunMoon", "false", "noFog", "false", "particleCap", string, "motionBlur", "false", "bloom", "false", "vividColors", "true", "flatItems", "false", "singleItemModels", "false", "hideEntityFire", "false", "hideGlowOutlines", "false", "hideGlint", "false", "mobDistance", string, "droppedItemDistance", "64", "decorationDistance", "96", "blockEntityDistance", "96", "hideBeaconBeams", "false", "textDisplayDistance", "64", "displayDistance", string, "nameTagDistance", "64", "hideFireOverlay", "true", "hideWaterOverlay", "false", "hideScreenOverlays", "false", "framerateLimit", "260", "renderDistance", "20", "cloudStatus", "FANCY", "cloudRange", "96", "cutoutLeaves", "true", "ambientOcclusion", "true", "biomeBlendRadius", "3", "mipmapLevels", "4", "maxAnisotropyBit", "2", "entityShadows", "true", "entityDistanceScaling", "1.0", "particles", "ALL", "chunkSectionFadeInTime", "0.5", "improvedTransparency", "false", "weatherRadius", "8", "vignette", "true", "menuBackgroundBlurriness", "3", "fovEffectScale", "1.0", "screenEffectScale", "0.5", "damageTiltStrength", "0.5", "bobView", "true");
        mapArray[2] = Presets.map("hideWeather", "false", "simpleSky", "false", "hideSunMoon", "false", "noFog", "false", "particleCap", "512", "motionBlur", "false", "bloom", "false", "vividColors", "false", "flatItems", "true", "singleItemModels", "true", "hideEntityFire", "false", "hideGlowOutlines", "false", "hideGlint", "false", "mobDistance", "96", "droppedItemDistance", "32", "decorationDistance", "48", "blockEntityDistance", "48", "hideBeaconBeams", "false", "textDisplayDistance", "32", "displayDistance", "96", "nameTagDistance", "32", "hideFireOverlay", "true", "hideWaterOverlay", "true", "hideScreenOverlays", "false", "framerateLimit", "260", "renderDistance", "16", "cloudStatus", "FAST", "cloudRange", "64", "cutoutLeaves", "true", "ambientOcclusion", "true", "biomeBlendRadius", "2", "mipmapLevels", "4", "maxAnisotropyBit", "1", "entityShadows", "false", "entityDistanceScaling", "1.0", "particles", "DECREASED", "chunkSectionFadeInTime", "0.0", "improvedTransparency", "false", "weatherRadius", "5", "vignette", "false", "menuBackgroundBlurriness", "0", "fovEffectScale", "0.5", "screenEffectScale", "0.25", "damageTiltStrength", "0.25", "bobView", "true");
        mapArray[3] = Presets.map("hideWeather", "true", "simpleSky", "true", "hideSunMoon", "false", "noFog", "false", "particleCap", "128", "motionBlur", "false", "bloom", "false", "vividColors", "false", "flatItems", "true", "singleItemModels", "true", "hideEntityFire", "false", "hideGlowOutlines", "false", "hideGlint", "false", "mobDistance", "64", "droppedItemDistance", "16", "decorationDistance", "32", "blockEntityDistance", "24", "hideBeaconBeams", "false", "textDisplayDistance", "24", "displayDistance", "64", "nameTagDistance", "24", "hideFireOverlay", "true", "hideWaterOverlay", "true", "hideScreenOverlays", "true", "framerateLimit", "260", "renderDistance", "12", "cloudStatus", "OFF", "cloudRange", "64", "cutoutLeaves", "false", "ambientOcclusion", "true", "biomeBlendRadius", "1", "mipmapLevels", "4", "maxAnisotropyBit", "1", "entityShadows", "false", "entityDistanceScaling", "0.75", "particles", "MINIMAL", "chunkSectionFadeInTime", "0.0", "improvedTransparency", "false", "weatherRadius", "3", "vignette", "false", "menuBackgroundBlurriness", "0", "fovEffectScale", "0.0", "screenEffectScale", "0.0", "damageTiltStrength", "0.0", "bobView", "false");
        mapArray[4] = Presets.map("hideWeather", "true", "simpleSky", "true", "hideSunMoon", "true", "noFog", "true", "particleCap", "0", "motionBlur", "false", "bloom", "false", "vividColors", "false", "flatItems", "true", "singleItemModels", "true", "hideEntityFire", "true", "hideGlowOutlines", "false", "hideGlint", "true", "mobDistance", "48", "droppedItemDistance", "12", "decorationDistance", "16", "blockEntityDistance", "16", "hideBeaconBeams", "true", "textDisplayDistance", "12", "displayDistance", "32", "nameTagDistance", "12", "hideFireOverlay", "true", "hideWaterOverlay", "true", "hideScreenOverlays", "true", "framerateLimit", "260", "renderDistance", "8", "cloudStatus", "OFF", "cloudRange", "32", "cutoutLeaves", "false", "ambientOcclusion", "false", "biomeBlendRadius", "0", "mipmapLevels", "4", "maxAnisotropyBit", "1", "entityShadows", "false", "entityDistanceScaling", "0.5", "particles", "MINIMAL", "chunkSectionFadeInTime", "0.0", "improvedTransparency", "false", "weatherRadius", "3", "vignette", "false", "menuBackgroundBlurriness", "0", "fovEffectScale", "0.0", "screenEffectScale", "0.0", "damageTiltStrength", "0.0", "bobView", "false");
        return mapArray;
    }

    private static Map<String, String> map(String ... stringArray) {
        LinkedHashMap<String, String> linkedHashMap = new LinkedHashMap<String, String>();
        int n = 0;
        while (n + 1 < stringArray.length) {
            linkedHashMap.put(stringArray[n], stringArray[n + 1]);
            n += 2;
        }
        return linkedHashMap;
    }

    public static void load() {
        customizedCache = null;
        custom.clear();
        if (Files.exists(FILE, new LinkOption[0])) {
            try (BufferedReader bufferedReader = Files.newBufferedReader(FILE);){
                custom.load(bufferedReader);
            }
            catch (IOException iOException) {
                UltraFps.LOGGER.warn("Could not read {}", (Object)FILE, (Object)iOException);
            }
        }
    }

    private static void store() {
        customizedCache = null;
        try {
            Files.createDirectories(FILE.getParent(), new FileAttribute[0]);
            try (BufferedWriter bufferedWriter = Files.newBufferedWriter(FILE, new OpenOption[0]);){
                custom.store(bufferedWriter, "UltraFPS custom presets (p0 = MAX ... p4 = ULTRA). Delete a line to fall back to the built-in value.");
            }
        }
        catch (IOException iOException) {
            UltraFps.LOGGER.warn("Could not write {}", (Object)FILE, (Object)iOException);
        }
    }

    public static String value(int n, String string) {
        String string2 = custom.getProperty("p" + n + "." + string);
        return string2 != null ? string2 : DEFAULTS[n].get(string);
    }

    public static boolean isCustomized(int n) {
        boolean[] blArray = customizedCache;
        if (blArray == null) {
            blArray = new boolean[NAMES.length];
            for (String string : custom.stringPropertyNames()) {
                for (int i = 0; i < blArray.length; ++i) {
                    if (!string.startsWith("p" + i + ".")) continue;
                    blArray[i] = true;
                }
            }
            customizedCache = blArray;
        }
        return n >= 0 && n < blArray.length && blArray[n];
    }

    public static void apply(int n) {
        Minecraft minecraft = Minecraft.getInstance();
        for (String string : MOD_KEYS) {
            String string2 = Presets.value(n, string);
            if (string2 == null) continue;
            UltraFpsConfig.setString(string, string2);
        }
        for (Map.Entry entry : VANILLA.entrySet()) {
            String string = Presets.value(n, (String)entry.getKey());
            if (string == null) continue;
            Presets.setOption((OptionInstance)((Function)entry.getValue()).apply(minecraft.options), string);
        }
        UltraFpsConfig.preset = n;
        UltraFps.recompute();
        minecraft.options.save();
        UltraFpsConfig.save();
        UltraFps.LOGGER.info("UltraFPS: applied preset {}", (Object)NAMES[n]);
    }

    public static void saveCurrent(int n) {
        Minecraft minecraft = Minecraft.getInstance();
        for (String string : MOD_KEYS) {
            custom.setProperty("p" + n + "." + string, UltraFpsConfig.getString(string));
        }
        for (Map.Entry entry : VANILLA.entrySet()) {
            custom.setProperty("p" + n + "." + (String)entry.getKey(), Presets.optionString((OptionInstance)((Function)entry.getValue()).apply(minecraft.options)));
        }
        Presets.store();
    }

    public static void reset(int n) {
        String string = "p" + n + ".";
        custom.stringPropertyNames().stream().filter(string2 -> string2.startsWith(string)).toList().forEach(custom::remove);
        Presets.store();
    }

    public static boolean differsFromCurrent(int n) {
        long l = System.currentTimeMillis();
        if (n == diffPreset && l - diffCheckedAt < 250L) {
            return diffResult;
        }
        diffPreset = n;
        diffCheckedAt = l;
        diffResult = Presets.computeDiffers(n);
        return diffResult;
    }

    private static boolean computeDiffers(int n) {
        Minecraft minecraft = Minecraft.getInstance();
        for (String string : MOD_KEYS) {
            String string2 = Presets.value(n, string);
            if (string2 == null || string2.equals(UltraFpsConfig.getString(string))) continue;
            return true;
        }
        for (Map.Entry entry : VANILLA.entrySet()) {
            String string;
            String string3 = Presets.value(n, (String)entry.getKey());
            if (string3 == null || Presets.sameValue(string3, string = Presets.optionString((OptionInstance)((Function)entry.getValue()).apply(minecraft.options)))) continue;
            return true;
        }
        return false;
    }

    public static String optionString(OptionInstance<?> optionInstance) {
        String string;
        Object object = optionInstance.get();
        if (object instanceof Enum) {
            Enum enum_ = (Enum)object;
            string = enum_.name();
        } else {
            string = String.valueOf(object);
        }
        return string;
    }

    private static boolean sameValue(String string, String string2) {
        if (string.equals(string2)) {
            return true;
        }
        try {
            return Math.abs(Double.parseDouble(string) - Double.parseDouble(string2)) < 1.0E-6;
        }
        catch (NumberFormatException numberFormatException) {
            return false;
        }
    }

    public static void setOption(OptionInstance optionInstance, String string) {
        Object comparable;
        Object object;
        block7: {
            object = optionInstance.get();
            try {
                if (object instanceof Boolean) {
                    comparable = Boolean.parseBoolean(string);
                    break block7;
                }
                if (object instanceof Integer) {
                    comparable = Integer.parseInt(string.trim());
                    break block7;
                }
                if (object instanceof Double) {
                    comparable = Double.parseDouble(string.trim());
                    break block7;
                }
                if (object instanceof Enum) {
                    Enum enum_ = (Enum)object;
                    comparable = Enum.valueOf(enum_.getDeclaringClass(), string.trim());
                    break block7;
                }
                return;
            }
            catch (RuntimeException runtimeException) {
                UltraFps.LOGGER.warn("UltraFPS: bad preset value '{}'", (Object)string);
                return;
            }
        }
        if (!((Object)comparable).equals(object)) {
            optionInstance.set(comparable);
        }
    }

    static {
        VANILLA.put("framerateLimit", Options::framerateLimit);
        VANILLA.put("renderDistance", Options::renderDistance);
        VANILLA.put("cloudStatus", Options::cloudStatus);
        VANILLA.put("cloudRange", Options::cloudRange);
        VANILLA.put("cutoutLeaves", Options::cutoutLeaves);
        VANILLA.put("ambientOcclusion", Options::ambientOcclusion);
        VANILLA.put("biomeBlendRadius", Options::biomeBlendRadius);
        VANILLA.put("mipmapLevels", Options::mipmapLevels);
        VANILLA.put("maxAnisotropyBit", Options::maxAnisotropyBit);
        VANILLA.put("entityShadows", Options::entityShadows);
        VANILLA.put("entityDistanceScaling", Options::entityDistanceScaling);
        VANILLA.put("particles", Options::particles);
        VANILLA.put("chunkSectionFadeInTime", Options::chunkSectionFadeInTime);
        VANILLA.put("improvedTransparency", Options::improvedTransparency);
        VANILLA.put("weatherRadius", Options::weatherRadius);
        VANILLA.put("vignette", Options::vignette);
        VANILLA.put("menuBackgroundBlurriness", Options::menuBackgroundBlurriness);
        VANILLA.put("fovEffectScale", Options::fovEffectScale);
        VANILLA.put("screenEffectScale", Options::screenEffectScale);
        VANILLA.put("damageTiltStrength", Options::damageTiltStrength);
        VANILLA.put("bobView", Options::bobView);
        DEFAULTS = Presets.buildDefaults();
        custom = new Properties();
        diffPreset = -1;
    }
}

