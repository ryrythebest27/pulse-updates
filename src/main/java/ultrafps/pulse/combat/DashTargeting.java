package ultrafps.pulse.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;

/** Limits real dash distance without steering or changing a target's hitbox. */
public final class DashTargeting {
    private DashTargeting() {}
    public static double approach(double requested, double distance, double gap) {
        return Math.min(requested, Math.max(0, distance - gap));
    }
    public static double limit(Minecraft mc, LocalPlayer player, double requested, double gap, Entity preferred) {
        if (preferred != null) {
            return limitBox(player, requested, gap, preferred.getBoundingBox().inflate(.1));
        }
        Vec3 eye = player.getEyePosition(), ray = player.getViewVector(1).scale(requested + gap + 5);
        double result = requested;
        for (Entity entity : mc.level.getEntities(player, player.getBoundingBox().expandTowards(ray).inflate(1), Entity::isPickable)) {
            var hit = entity.getBoundingBox().inflate(.1).clip(eye, eye.add(ray));
            if (hit.isPresent()) result = approach(result, hit.get().subtract(eye).horizontalDistance(), gap);
        }
        return result;
    }
    public static double gapToBox(LocalPlayer player, AABB box, double gap) {
        double dx = Math.max(0, Math.max(box.minX - player.getX(), player.getX() - box.maxX));
        double dz = Math.max(0, Math.max(box.minZ - player.getZ(), player.getZ() - box.maxZ));
        return Math.hypot(dx, dz) - gap;
    }
    public static double limitBox(LocalPlayer player, double requested, double gap, AABB box) {
        return Math.min(requested, Math.max(0, gapToBox(player, box, gap)));
    }
}
