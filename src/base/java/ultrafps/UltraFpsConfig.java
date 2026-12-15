/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.loader.api.FabricLoader
 */
package ultrafps;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import ultrafps.UltraFps;

public final class UltraFpsConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("ultrafps.properties");
    public static final int ALL = 1000;
    private static final int CURRENT_VERSION = 3;
    public static int configVersion = 3;
    public static boolean applyFpsProfile = true;
    public static boolean profileApplied = false;
    public static boolean applyEffectsProfile = true;
    public static boolean effectsProfileApplied = false;
    public static int preset = 3;
    public static boolean hideWeather = true;
    public static boolean simpleSky = true;
    public static boolean hideSunMoon = false;
    public static boolean noFog = false;
    public static boolean fullbright = false;
    public static int particleCap = 256;
    public static boolean motionBlur = false;
    public static boolean bloom = false;
    public static boolean vividColors = false;
    public static boolean flatItems = true;
    public static boolean singleItemModels = true;
    public static boolean hideEntityFire = false;
    public static boolean hideGlowOutlines = false;
    public static boolean hideGlint = false;
    public static int mobDistance = 64;
    public static int droppedItemDistance = 16;
    public static int decorationDistance = 32;
    public static int blockEntityDistance = 24;
    public static boolean hideBeaconBeams = false;
    public static int textDisplayDistance = 24;
    public static int displayDistance = 64;
    public static int nameTagDistance = 24;
    public static boolean hideFireOverlay = true;
    public static boolean hideWaterOverlay = true;
    public static boolean hideScreenOverlays = true;
    public static boolean hideBossBars = false;
    public static boolean hideScoreboard = false;
    public static boolean hideEffectIcons = false;
    public static boolean hideItemName = false;
    public static String crosshairMode = "auto";
    public static boolean showFps = false;
    public static boolean recordProfile = false;
    public static int menuKey = 229;
    private static final String[][] LAYOUT = new String[][]{{"# UltraFPS settings. Easier: press Right Shift in game for the control panel."}, {"# Distances are blocks: 0 = hide all, 1000 = never hide."}, {"configVersion"}, {""}, {"# one-time vanilla setting profiles"}, {"applyFpsProfile"}, {"profileApplied"}, {"applyEffectsProfile"}, {"effectsProfileApplied"}, {""}, {"# selected preset: 0 MAX, 1 QUALITY, 2 BALANCED, 3 FAST, 4 ULTRA"}, {"preset"}, {""}, {"# world"}, {"hideWeather"}, {"simpleSky"}, {"hideSunMoon"}, {"noFog"}, {"fullbright"}, {"particleCap"}, {""}, {"# cinematic extras (cost fps)"}, {"motionBlur"}, {"bloom"}, {"vividColors"}, {""}, {"# entities"}, {"flatItems"}, {"singleItemModels"}, {"hideEntityFire"}, {"hideGlowOutlines"}, {"hideGlint"}, {"mobDistance"}, {"droppedItemDistance"}, {"decorationDistance"}, {""}, {"# text & blocks"}, {"blockEntityDistance"}, {"hideBeaconBeams"}, {"textDisplayDistance"}, {"displayDistance"}, {"nameTagDistance"}, {""}, {"# screen & hud (crosshairMode: auto / solid / vanilla)"}, {"hideFireOverlay"}, {"hideWaterOverlay"}, {"hideScreenOverlays"}, {"hideBossBars"}, {"hideScoreboard"}, {"hideEffectIcons"}, {"hideItemName"}, {"crosshairMode"}, {"showFps"}, {""}, {"# system (menuKey 229 = Right Shift)"}, {"recordProfile"}, {"menuKey"}};
    private static final Map<String, Field> FIELDS = new HashMap<String, Field>();

    private UltraFpsConfig() {
    }

    public static void load() {
        Properties properties = new Properties();
        if (Files.exists(FILE, new LinkOption[0])) {
            try (BufferedReader bufferedReader = Files.newBufferedReader(FILE);){
                properties.load(bufferedReader);
            }
            catch (IOException iOException) {
                UltraFps.LOGGER.warn("Could not read {}, using defaults", (Object)FILE, (Object)iOException);
            }
        }
        int n = UltraFpsConfig.parseInt(properties.getProperty("configVersion"), 1);
        for (String[] stringArray : LAYOUT) {
            String string;
            String string2 = stringArray[0];
            if (string2.isEmpty() || string2.startsWith("#") || string2.equals("configVersion") || (string = properties.getProperty(string2)) == null) continue;
            UltraFpsConfig.setString(string2, string.trim());
        }
        if (n < 3) {
            UltraFpsConfig.migrateFromV2(properties);
        }
        configVersion = 3;
        String string = crosshairMode.toLowerCase(Locale.ROOT);
        crosshairMode = string.equals("solid") || string.equals("vanilla") ? string : "auto";
        preset = Math.max(0, Math.min(4, preset));
        UltraFpsConfig.save();
    }

    private static void migrateFromV2(Properties properties) {
        String[] stringArray;
        for (String string : stringArray = new String[]{"blockEntityDistance", "droppedItemDistance", "decorationDistance", "mobDistance", "textDisplayDistance", "displayDistance", "nameTagDistance"}) {
            if (!"0".equals(properties.getProperty(string, "").trim())) continue;
            UltraFpsConfig.setString(string, Integer.toString(1000));
        }
        UltraFps.LOGGER.info("UltraFPS: migrated config to v3 (0 now means hide all, {} = never hide)", (Object)1000);
    }

    public static void save() {
        StringBuilder stringBuilder = new StringBuilder();
        for (String[] stringArray : LAYOUT) {
            String string = stringArray[0];
            if (string.isEmpty() || string.startsWith("#")) {
                stringBuilder.append(string).append('\n');
                continue;
            }
            stringBuilder.append(string).append('=').append(UltraFpsConfig.getString(string)).append('\n');
        }
        try {
            Files.createDirectories(FILE.getParent(), new FileAttribute[0]);
            try (BufferedWriter bufferedWriter = Files.newBufferedWriter(FILE, new OpenOption[0]);){
                bufferedWriter.write(stringBuilder.toString());
            }
        }
        catch (IOException iOException) {
            UltraFps.LOGGER.warn("Could not write {}", (Object)FILE, (Object)iOException);
        }
    }

    public static String getString(String string) {
        try {
            Object object = UltraFpsConfig.field(string).get(null);
            return String.valueOf(object);
        }
        catch (ReflectiveOperationException reflectiveOperationException) {
            return "";
        }
    }

    public static void setString(String string, String string2) {
        try {
            Field field = UltraFpsConfig.field(string);
            Class<?> clazz = field.getType();
            if (clazz == Boolean.TYPE) {
                field.setBoolean(null, Boolean.parseBoolean(string2));
            } else if (clazz == Integer.TYPE) {
                field.setInt(null, Math.max(0, UltraFpsConfig.parseInt(string2, field.getInt(null))));
            } else if (clazz == String.class) {
                field.set(null, string2);
            }
        }
        catch (ReflectiveOperationException reflectiveOperationException) {
            UltraFps.LOGGER.warn("UltraFPS: unknown setting {}", (Object)string);
        }
    }

    private static Field field(String string) throws NoSuchFieldException {
        Field field = FIELDS.get(string);
        if (field == null) {
            field = UltraFpsConfig.class.getField(string);
            FIELDS.put(string, field);
        }
        return field;
    }

    public static boolean getBool(String string) {
        try {
            return UltraFpsConfig.field(string).getBoolean(null);
        }
        catch (ReflectiveOperationException reflectiveOperationException) {
            return false;
        }
    }

    public static int getInt(String string) {
        try {
            return UltraFpsConfig.field(string).getInt(null);
        }
        catch (ReflectiveOperationException reflectiveOperationException) {
            return 0;
        }
    }

    private static int parseInt(String string, int n) {
        if (string == null) {
            return n;
        }
        try {
            return Integer.parseInt(string.trim());
        }
        catch (NumberFormatException numberFormatException) {
            return n;
        }
    }
}

