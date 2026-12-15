/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Camera
 *  net.minecraft.client.Minecraft
 *  net.minecraft.util.Mth
 */
package ultrafps;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

public final class MotionBlur {
    public static final String BLOCK = "UltraMotionBlur";
    private static final float EXPOSURE = 0.009090909f;
    private static final float MAX_LENGTH = 0.04f;
    private static final float SMOOTHING = 0.03f;
    private static boolean has;
    private static long lastNanos;
    private static float lastYaw;
    private static float lastPitch;
    private static float yawSpeed;
    private static float pitchSpeed;
    private static float velX;
    private static float velY;
    private static boolean active;

    private MotionBlur() {
    }

    public static boolean update(Minecraft minecraft) {
        float f;
        Camera camera = minecraft.gameRenderer.mainCamera();
        long l = System.nanoTime();
        if (minecraft.level == null || !camera.isInitialized()) {
            MotionBlur.reset();
            return false;
        }
        float f2 = camera.yRot();
        float f3 = camera.xRot();
        if (!has) {
            has = true;
            lastNanos = l;
            lastYaw = f2;
            lastPitch = f3;
            return false;
        }
        float f4 = (float)(l - lastNanos) / 1.0E9f;
        lastNanos = l;
        float f5 = Mth.wrapDegrees((float)(f2 - lastYaw));
        float f6 = f3 - lastPitch;
        lastYaw = f2;
        lastPitch = f3;
        if (f4 <= 0.0f) {
            return active;
        }
        f4 = Math.min(f4, 0.1f);
        if (Math.abs(f5) > 50.0f || Math.abs(f6) > 50.0f) {
            f5 = 0.0f;
            f6 = 0.0f;
            yawSpeed = 0.0f;
            pitchSpeed = 0.0f;
        }
        float f7 = 1.0f - (float)Math.exp(-f4 / 0.03f);
        yawSpeed += (f5 / f4 - yawSpeed) * f7;
        pitchSpeed += (f6 / f4 - pitchSpeed) * f7;
        float f8 = Math.max(10.0f, Math.min(170.0f, camera.getFov()));
        float f9 = (float)Math.tan(Math.toRadians(f8) * 0.5);
        int n = minecraft.getWindow().getWidth();
        int n2 = Math.max(1, minecraft.getWindow().getHeight());
        float f10 = (float)n / (float)n2;
        float f11 = (float)Math.toRadians(yawSpeed * 0.009090909f) / (2.0f * f9 * f10);
        float f12 = (float)Math.sqrt(f11 * f11 + (f = (float)Math.toRadians(pitchSpeed * 0.009090909f) / (2.0f * f9)) * f);
        if (f12 > 0.04f) {
            f11 *= 0.04f / f12;
            f *= 0.04f / f12;
            f12 = 0.04f;
        }
        velX = -f11;
        velY = f;
        float f13 = f12 * (float)n;
        if (active ? f13 < 0.75f : f13 > 1.5f) {
            active = !active;
        }
        return active;
    }

    public static float velocityX() {
        return velX;
    }

    public static float velocityY() {
        return velY;
    }

    public static void reset() {
        has = false;
        active = false;
        yawSpeed = 0.0f;
        pitchSpeed = 0.0f;
        velX = 0.0f;
        velY = 0.0f;
    }
}

