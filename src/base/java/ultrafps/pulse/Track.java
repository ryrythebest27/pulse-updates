/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.player.LocalPlayer
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.phys.EntityHitResult
 *  net.minecraft.world.phys.HitResult
 *  net.minecraft.world.phys.Vec3
 */
package ultrafps.pulse;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class Track {
    private static final long[] left = new long[64];
    private static final long[] right = new long[64];
    private static int li;
    private static int ri;
    private static Vec3 lastPos;
    private static double speed;
    private static double lastReach;
    private static long reachAt;
    private static int combo;
    private static long comboAt;
    private static int pendingTarget;
    private static long pendingAt;
    private static int lastPlayerHurt;
    private static int lastTarget;
    private static long lastTargetAt;
    private static long lastTimePacketNanos;
    private static long lastGameTime;
    private static double tps;
    private static boolean tpsKnown;
    private static long joinedAt;
    private static boolean inWorld;

    private Track() {
    }

    static void click(int n) {
        long l = System.currentTimeMillis();
        if (n == 1) {
            Track.left[Track.li++ & 0x3F] = l;
        } else if (n == 3) {
            Track.right[Track.ri++ & 0x3F] = l;
        }
    }

    public static int cpsLeft() {
        return Track.count(left);
    }

    public static int cpsRight() {
        return Track.count(right);
    }

    private static int count(long[] lArray) {
        long l = System.currentTimeMillis() - 1000L;
        int n = 0;
        for (long l2 : lArray) {
            if (l2 <= l) continue;
            ++n;
        }
        return n;
    }

    public static double speed() {
        return speed;
    }

    public static double reach() {
        return System.currentTimeMillis() - reachAt < 3000L ? lastReach : -1.0;
    }

    public static long reachAge() {
        return System.currentTimeMillis() - reachAt;
    }

    public static int combo() {
        return System.currentTimeMillis() - comboAt < 3000L ? combo : 0;
    }

    public static int lastTarget(long l) {
        return System.currentTimeMillis() - lastTargetAt < l ? lastTarget : -1;
    }

    public static void onAttack(Minecraft minecraft, Entity entity) {
        EntityHitResult entityHitResult;
        LocalPlayer localPlayer = minecraft.player;
        if (localPlayer == null || entity == null) {
            return;
        }
        HitResult hitResult = minecraft.hitResult;
        Vec3 vec3 = localPlayer.getEyePosition();
        lastReach = hitResult instanceof EntityHitResult && (entityHitResult = (EntityHitResult)hitResult).getEntity() == entity ? vec3.distanceTo(hitResult.getLocation()) : Math.sqrt(entity.getBoundingBox().distanceToSqr(vec3));
        reachAt = System.currentTimeMillis();
        lastTarget = entity.getId();
        lastTargetAt = reachAt;
        pendingTarget = entity.getId();
        pendingAt = reachAt;
    }

    public static double tps() {
        return tps;
    }

    public static boolean tpsKnown() {
        return tpsKnown;
    }

    public static void onServerTime(long l) {
        long l2 = System.nanoTime();
        if (lastGameTime >= 0L && lastTimePacketNanos > 0L) {
            double d = (double)(l2 - lastTimePacketNanos) / 1.0E9;
            long l3 = l - lastGameTime;
            if (d > 0.3 && l3 >= 0L && l3 < 400L) {
                double d2 = Math.min(20.0, (double)l3 / d);
                tps = tpsKnown ? tps + (d2 - tps) * 0.35 : d2;
                tpsKnown = true;
            }
        }
        lastGameTime = l;
        lastTimePacketNanos = l2;
    }

    public static long sessionMillis() {
        return inWorld ? System.currentTimeMillis() - joinedAt : 0L;
    }

    static void tick(Minecraft mc) {
        var player = mc.player;
        if (player == null || mc.level == null) {
            inWorld = false;
            lastPos = null;
            tpsKnown = false;
            lastGameTime = -1L;
            combo = 0;
            pendingTarget = -1;
            return;
        }
        if (!inWorld) {
            inWorld = true;
            joinedAt = System.currentTimeMillis();
        }
        Vec3 position = player.position();
        if (lastPos != null) {
            double dx = position.x - lastPos.x;
            double dz = position.z - lastPos.z;
            double measuredSpeed = Math.sqrt(dx * dx + dz * dz) * 20.0;
            speed += (measuredSpeed - speed) * 0.5;
        }
        lastPos = position;
        long now = System.currentTimeMillis();
        if (pendingTarget >= 0) {
            var target = mc.level.getEntity(pendingTarget);
            if (target instanceof LivingEntity living && living.hurtTime > 0 && now - pendingAt < 600L) {
                combo = now - comboAt < 3000L ? combo + 1 : 1;
                comboAt = now;
                pendingTarget = -1;
            } else if (!(target instanceof LivingEntity) || now - pendingAt >= 600L) {
                pendingTarget = -1;
            }
        }
        if (player.hurtTime > 0 && lastPlayerHurt == 0) combo = 0;
        lastPlayerHurt = player.hurtTime;
    }

    static {
        lastReach = -1.0;
        pendingTarget = -1;
        lastTarget = -1;
        lastGameTime = -1L;
        tps = 20.0;
    }
}

