/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Camera
 *  net.minecraft.client.Minecraft
 *  net.minecraft.world.phys.Vec3
 *  org.joml.Quaternionf
 *  org.joml.Vector3f
 */
package ultrafps.pulse.gfx;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class Projector {
    private static final Quaternionf inv = new Quaternionf();
    private static final Vector3f tmp = new Vector3f();
    private static double cx;
    private static double cy;
    private static double cz;
    private static float tanHalf;
    private static float aspect;
    private static float sw;
    private static float sh;
    private static boolean ready;

    private Projector() {
    }

    public static void begin(Minecraft minecraft) {
        Camera camera = minecraft.gameRenderer.mainCamera();
        ready = camera.isInitialized();
        if (!ready) {
            return;
        }
        Vec3 vec3 = camera.position();
        cx = vec3.x;
        cy = vec3.y;
        cz = vec3.z;
        camera.rotation().conjugate(inv);
        tanHalf = (float)Math.tan(Math.toRadians(camera.getFov()) * 0.5);
        sw = minecraft.getWindow().getGuiScaledWidth();
        sh = minecraft.getWindow().getGuiScaledHeight();
        aspect = sw / Math.max(1.0f, sh);
    }

    public static boolean project(double d, double d2, double d3, float[] fArray) {
        if (!ready) {
            return false;
        }
        tmp.set((float)(d - cx), (float)(d2 - cy), (float)(d3 - cz));
        float f = tmp.length();
        inv.transform(tmp);
        float f2 = -Projector.tmp.z;
        if (f2 < 0.05f) {
            return false;
        }
        float f3 = Projector.tmp.x / (f2 * tanHalf * aspect);
        float f4 = Projector.tmp.y / (f2 * tanHalf);
        fArray[0] = (f3 + 1.0f) * 0.5f * sw;
        fArray[1] = (1.0f - f4) * 0.5f * sh;
        fArray[2] = f;
        return true;
    }

    public static boolean direction(double d, double d2, double d3, float[] fArray) {
        if (!ready) {
            return false;
        }
        tmp.set((float)(d - cx), (float)(d2 - cy), (float)(d3 - cz));
        inv.transform(tmp);
        float f = Projector.tmp.x / (tanHalf * aspect);
        float f2 = -Projector.tmp.y / tanHalf;
        float f3 = (float)Math.sqrt(f * f + f2 * f2);
        if (f3 < 1.0E-4f) {
            fArray[0] = 0.0f;
            fArray[1] = 1.0f;
        } else {
            fArray[0] = f / f3;
            fArray[1] = f2 / f3;
        }
        return true;
    }

    public static double camX() {
        return cx;
    }

    public static double camY() {
        return cy;
    }

    public static double camZ() {
        return cz;
    }
}

