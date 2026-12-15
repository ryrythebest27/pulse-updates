/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 */
package ultrafps;

import java.nio.file.Path;
import java.time.Duration;
import jdk.jfr.Configuration;
import jdk.jfr.Recording;
import net.minecraft.client.Minecraft;
import ultrafps.UltraFps;
import ultrafps.UltraFpsConfig;

public final class ProfileRecorder {
    private static final long WARMUP_MS = 30000L;
    private static final long RECORD_MS = 90000L;
    private static long inWorldSince = -1L;
    private static long recordStart = -1L;
    private static long lastFpsLog = 0L;
    private static Recording recording;
    private static boolean done;

    private ProfileRecorder() {
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static void tick(Minecraft minecraft) {
        if (done || !UltraFpsConfig.recordProfile) {
            return;
        }
        long l = System.currentTimeMillis();
        if (recording == null) {
            if (minecraft.level == null) {
                inWorldSince = -1L;
                return;
            }
            if (inWorldSince < 0L) {
                inWorldSince = l;
                UltraFps.LOGGER.info("UltraFPS: in a world, performance recording starts in 30 s");
            }
            if (l - inWorldSince < 30000L) {
                return;
            }
            try {
                recording = new Recording(Configuration.getConfiguration("profile"));
                // Performance recording must not collect launch arguments, environment or other processes.
                ultrafps.pulse.security.RecordingPrivacy.apply(recording);
                recording.setName("UltraFPS");
                recording.setMaxAge(Duration.ofMinutes(5L));
                recording.start();
                recordStart = l;
                UltraFps.LOGGER.info("UltraFPS: performance recording started (90 s)");
            }
            catch (Throwable throwable) {
                UltraFps.LOGGER.warn("UltraFPS: could not start performance recording", throwable);
                ProfileRecorder.finish();
            }
            return;
        }
        if (l - lastFpsLog >= 5000L) {
            lastFpsLog = l;
            UltraFps.LOGGER.info("UltraFPS: fps={} focused={} inWorld={}", (Object)minecraft.getFps(), (Object)minecraft.isWindowActive(), (Object)(minecraft.level != null ? 1 : 0));
        }
        if (l - recordStart >= 90000L) {
            Path path = minecraft.gameDirectory.toPath().resolve("ultrafps-profile.jfr");
            try {
                recording.stop();
                recording.dump(path);
                UltraFps.LOGGER.info("UltraFPS: performance recording saved to {}", (Object)path);
            }
            catch (Throwable throwable) {
                UltraFps.LOGGER.warn("UltraFPS: could not save performance recording", throwable);
            }
            finally {
                recording.close();
                ProfileRecorder.finish();
            }
        }
    }

    private static void finish() {
        done = true;
        recording = null;
        UltraFpsConfig.recordProfile = false;
        UltraFpsConfig.save();
    }
}

