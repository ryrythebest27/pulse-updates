package ultrafps.pulse.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Extends selection only for the existing manual attack call. */
public final class ReachActions {
    private ReachActions() {}

    public static boolean enabled() {
        return CombatModules.reach != null && CombatModules.reach.active();
    }

    public static Vec3 hitPoint(Minecraft mc, LivingEntity target) {
        Vec3 center = CombatActions.aimPoint(target);
        return target.getBoundingBox().clip(mc.player.getEyePosition(), center).orElse(center);
    }

    public static EntityHitResult pick(Minecraft mc) {
        if (!enabled() || !CombatActions.playing(mc)) return null;
        Vec3 eye = mc.player.getEyePosition();
        Vec3 end = eye.add(mc.player.getViewVector(1).scale(CombatModules.reach.distance.v));
        BlockHitResult obstruction = mc.level.clip(new ClipContext(eye, end,
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
        double nearest = eye.distanceToSqr(end);
        if (obstruction.getType() != HitResult.Type.MISS) nearest = eye.distanceToSqr(obstruction.getLocation());
        // Preserve closer vanilla targets such as boats, even though we extend only living targets.
        if (mc.hitResult != null && mc.hitResult.getType() != HitResult.Type.MISS)
            nearest = Math.min(nearest, eye.distanceToSqr(mc.hitResult.getLocation()));
        EntityHitResult result = null;
        AABB search = mc.player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1);
        for (LivingEntity target : mc.level.getEntitiesOfClass(LivingEntity.class, search, entity -> true)) {
            if (target == mc.player || !target.isAlive() || target.isRemoved() || target.isSpectator()
                || !target.isPickable() || !target.isAttackable() || mc.player.isPassengerOfSameVehicle(target) || Friends.isFriend(target)) continue;
            AABB box = target.getBoundingBox();
            Vec3 point = box.contains(eye) ? eye : box.clip(eye, end).orElse(null);
            if (point == null) continue;
            double distance = eye.distanceToSqr(point);
            if (distance < nearest) {
                nearest = distance;
                result = new EntityHitResult(target, point);
            }
        }
        return result;
    }
}
