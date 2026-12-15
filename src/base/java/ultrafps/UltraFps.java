/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.api.ClientModInitializer
 *  net.minecraft.client.CloudStatus
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.Options
 *  net.minecraft.client.PreferredGraphicsApi
 *  net.minecraft.server.level.ParticleStatus
 *  org.apache.logging.log4j.LogManager
 *  org.apache.logging.log4j.Logger
 */
package ultrafps;

import java.lang.reflect.Field;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.PreferredGraphicsApi;
import net.minecraft.server.level.ParticleStatus;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ultrafps.Presets;
import ultrafps.UltraFpsConfig;

public final class UltraFps
implements ClientModInitializer {
    public static final Logger LOGGER = LogManager.getLogger((String)"UltraFPS");
    public static double blockEntityDistSq = Double.MAX_VALUE;
    public static double droppedItemDistSq = Double.MAX_VALUE;
    public static double decorationDistSq = Double.MAX_VALUE;
    public static double mobDistSq = Double.MAX_VALUE;
    public static double textDisplayDistSq = Double.MAX_VALUE;
    public static double displayDistSq = Double.MAX_VALUE;
    public static double nameTagDistSq = Double.MAX_VALUE;
    public static boolean solidCrosshair = false;
    private static PreferredGraphicsApi startupBackendCache;

    public void onInitializeClient() {
        UltraFpsConfig.load();
        Presets.load();
        UltraFps.recompute();
        LOGGER.info("UltraFPS: performance recording {}", (Object)(UltraFpsConfig.recordProfile ? "armed" : "off"));
        LOGGER.info("Pulse {} loaded (weather={}, sky={}, particles<={}, BE<={}m, items<={}m, decor<={}m)", net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("pulse").orElseThrow().getMetadata().getVersion().getFriendlyString(), (!UltraFpsConfig.hideWeather ? 1 : 0), (!UltraFpsConfig.simpleSky ? 1 : 0), UltraFpsConfig.particleCap, UltraFpsConfig.blockEntityDistance, UltraFpsConfig.droppedItemDistance, UltraFpsConfig.decorationDistance);
    }

    public static void recompute() {
        blockEntityDistSq = UltraFps.sq(UltraFpsConfig.blockEntityDistance);
        droppedItemDistSq = UltraFps.sq(UltraFpsConfig.droppedItemDistance);
        decorationDistSq = UltraFps.sq(UltraFpsConfig.decorationDistance);
        mobDistSq = UltraFps.sq(UltraFpsConfig.mobDistance);
        textDisplayDistSq = UltraFps.sq(UltraFpsConfig.textDisplayDistance);
        displayDistSq = UltraFps.sq(UltraFpsConfig.displayDistance);
        nameTagDistSq = UltraFps.sq(UltraFpsConfig.nameTagDistance);
    }

    public static void refreshCrosshair() {
        String string = UltraFpsConfig.crosshairMode;
        solidCrosshair = string.equals("solid") || string.equals("auto") && UltraFps.runningVulkan();
    }

    public static PreferredGraphicsApi startupBackend() {
        PreferredGraphicsApi preferredGraphicsApi = startupBackendCache;
        if (preferredGraphicsApi != null) {
            return preferredGraphicsApi;
        }
        Minecraft minecraft = Minecraft.getInstance();
        try {
            Field field = Options.class.getDeclaredField("preferredGraphicsBackendFromStartup");
            field.setAccessible(true);
            Object object = field.get(minecraft.options);
            if (object instanceof PreferredGraphicsApi) {
                PreferredGraphicsApi preferredGraphicsApi2;
                startupBackendCache = preferredGraphicsApi2 = (PreferredGraphicsApi)object;
                return preferredGraphicsApi2;
            }
        }
        catch (ReflectiveOperationException | RuntimeException exception) {
            // empty catch block
        }
        return (PreferredGraphicsApi)minecraft.options.preferredGraphicsBackend().get();
    }

    public static boolean runningVulkan() {
        return UltraFps.startupBackend() == PreferredGraphicsApi.VULKAN;
    }

    public static boolean rendererRestartPending() {
        PreferredGraphicsApi preferredGraphicsApi = (PreferredGraphicsApi)Minecraft.getInstance().options.preferredGraphicsBackend().get();
        PreferredGraphicsApi preferredGraphicsApi2 = UltraFps.startupBackend();
        boolean bl = preferredGraphicsApi == PreferredGraphicsApi.VULKAN;
        boolean bl2 = preferredGraphicsApi2 == PreferredGraphicsApi.VULKAN;
        return bl != bl2;
    }

    public static void reapplyProfiles() {
        Minecraft minecraft = Minecraft.getInstance();
        UltraFps.applyProfileOnce(minecraft);
        UltraFps.applyEffectsProfileOnce(minecraft);
    }

    private static double sq(int n) {
        return n >= 1000 ? Double.MAX_VALUE : (double)n * (double)n;
    }

    public static void onFirstTick(Minecraft minecraft) {
        UltraFps.refreshCrosshair();
        LOGGER.info("UltraFPS crosshair: {}", (Object)(solidCrosshair ? "solid" : "vanilla"));
        UltraFps.applyProfileOnce(minecraft);
        UltraFps.applyEffectsProfileOnce(minecraft);
    }

    private static void applyEffectsProfileOnce(Minecraft minecraft) {
        if (!UltraFpsConfig.applyEffectsProfile || UltraFpsConfig.effectsProfileApplied) {
            return;
        }
        Options options = minecraft.options;
        try {
            options.fovEffectScale().set(0.0);
            options.screenEffectScale().set(0.0);
            options.darknessEffectScale().set(0.0);
            options.damageTiltStrength().set(0.0);
            options.bobView().set(false);
            options.hideLightningFlash().set(true);
            options.save();
            LOGGER.info("UltraFPS applied its effects-off profile");
        }
        catch (Throwable throwable) {
            LOGGER.warn("UltraFPS could not apply every effects setting", throwable);
        }
        UltraFpsConfig.effectsProfileApplied = true;
        UltraFpsConfig.save();
    }

    private static void applyProfileOnce(Minecraft minecraft) {
        if (!UltraFpsConfig.applyFpsProfile || UltraFpsConfig.profileApplied) {
            return;
        }
        Options options = minecraft.options;
        try {
            options.enableVsync().set(false);
            options.framerateLimit().set(260);
            options.cloudStatus().set(CloudStatus.OFF);
            options.cutoutLeaves().set(false);
            options.vignette().set(false);
            options.entityShadows().set(false);
            options.improvedTransparency().set(false);
            options.chunkSectionFadeInTime().set(0.0);
            options.menuBackgroundBlurriness().set(0);
            options.weatherRadius().set(3);
            options.particles().set(ParticleStatus.MINIMAL);
            options.save();
            LOGGER.info("UltraFPS applied its FPS settings profile");
        }
        catch (Throwable throwable) {
            LOGGER.warn("UltraFPS could not apply every setting", throwable);
        }
        UltraFpsConfig.profileApplied = true;
        UltraFpsConfig.save();
    }
}

