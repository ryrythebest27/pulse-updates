package ultrafps.pulse.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Low-arc bow interception with discrete arrow drag, gravity and shooter momentum. */
public final class BowAim {
    private static LivingEntity aimed;
    private static net.minecraft.client.player.LocalPlayer owner;
    public record Solution(float yaw, float pitch, double ticks, Vec3 velocity) {}
    private BowAim() {}
    public static boolean drawing(Minecraft mc) {
        return CombatModules.aim != null && CombatModules.aim.active() && CombatModules.aim.bow.v
            && CombatActions.playing(mc) && mc.player.isUsingItem() && mc.player.getUseItem().is(Items.BOW);
    }
    public static LivingEntity target(Minecraft mc) {
        return owner == mc.player && drawing(mc) && eligible(mc, aimed) ? aimed : null;
    }
    public static Vec3 displacement(Vec3 velocity, double ticks) {
        int whole = (int)Math.floor(ticks); double fraction = ticks - whole, decay = Math.pow(.99, whole);
        double sum = (1 - decay) / .01, weight = sum + fraction * decay;
        double drop = .05 / .01 * (whole - sum + fraction * (1 - decay));
        return velocity.scale(weight).add(0, -drop, 0);
    }
    private static Vec3 required(Vec3 delta, Vec3 targetMovement, Vec3 inherited, double ticks) {
        int whole = (int)Math.floor(ticks); double fraction = ticks - whole, decay = Math.pow(.99, whole);
        double sum = (1 - decay) / .01, weight = sum + fraction * decay;
        double drop = .05 / .01 * (whole - sum + fraction * (1 - decay));
        return delta.add(targetMovement.scale(ticks)).add(0, drop, 0).scale(1 / weight).subtract(inherited);
    }
    public static Solution solve(Vec3 origin, Vec3 target, Vec3 targetMovement, Vec3 inherited, double speed) {
        if (!origin.isFinite() || !target.isFinite() || !targetMovement.isFinite() || !inherited.isFinite() || !Double.isFinite(speed) || speed < .3) return null;
        Vec3 delta = target.subtract(origin); double previous = .01;
        for (double time = .25; time <= 120; time += .25) {
            if (required(delta, targetMovement, inherited, time).length() > speed) { previous = time; continue; }
            double low = previous, high = time;
            for (int i = 0; i < 28; i++) {
                double mid = (low + high) * .5;
                if (required(delta, targetMovement, inherited, mid).length() > speed) low = mid; else high = mid;
            }
            double ticks = (low + high) * .5;
            Vec3 direction = required(delta, targetMovement, inherited, ticks).normalize();
            float yaw = (float)Math.toDegrees(Math.atan2(direction.z, direction.x)) - 90;
            float pitch = (float)-Math.toDegrees(Math.atan2(direction.y, direction.horizontalDistance()));
            return new Solution(yaw, pitch, ticks, direction.scale(speed).add(inherited));
        }
        return null;
    }
    public static boolean eligible(Minecraft mc, LivingEntity entity) {
        var settings = CombatModules.aim;
        return entity != null && entity != mc.player && entity.isAlive() && !entity.isRemoved() && !entity.isSpectator()
            && (!ComboAssist.enabled()||entity==ComboAssist.target(mc))
            && (entity instanceof Player && settings.targets.v != 1 || entity instanceof Mob && settings.targets.v != 0)
            && !mc.player.isAlliedTo(entity) && !Friends.isFriend(entity)
            && mc.player.getEyePosition().distanceToSqr(CombatActions.aimPoint(entity)) <= settings.bowRange.v * settings.bowRange.v
            && CombatActions.visible(mc, CombatActions.aimPoint(entity));
    }
    private static boolean clearPath(Minecraft mc, Vec3 origin, Solution shot) {
        Vec3 previous = origin;
        for (double time = .5; ; time += .5) {
            double end = Math.min(time, shot.ticks()); Vec3 point = origin.add(displacement(shot.velocity(), end));
            if (!mc.level.hasChunkAt(BlockPos.containing(point)) || mc.level.clip(new ClipContext(previous, point,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)).getType() != HitResult.Type.MISS) return false;
            if (time >= shot.ticks()) return true;
            previous = point;
        }
    }
    public static boolean apply(Minecraft mc) {
        if (!drawing(mc)) { owner = null; aimed = null; return false; }
        var settings = CombatModules.aim; double speed = BowItem.getPowerForTime(mc.player.getTicksUsingItem()) * 3;
        Vec3 origin = mc.player.getEyePosition().add(0, -.1, 0), view = mc.player.getViewVector(1);
        Vec3 movement = ProjectileBoosts.launchMovement(mc.player);
        Vec3 inherited = new Vec3(movement.x, mc.player.onGround() ? 0 : movement.y, movement.z);
        Solution best = null; double bestAngle = Double.MAX_VALUE; aimed = null; owner = mc.player;
        for (LivingEntity entity : mc.level.getEntitiesOfClass(LivingEntity.class, mc.player.getBoundingBox().inflate(settings.bowRange.v), e -> true)) {
            if (!eligible(mc, entity)) continue;
            Vec3 target = CombatActions.aimPoint(entity);
            double angle = Math.toDegrees(Math.acos(Mth.clamp(view.dot(target.subtract(origin).normalize()), -1, 1)));
            if (angle > settings.bowFov.v / 2 || angle >= bestAngle) continue;
            Vec3 velocity = settings.bowLead.v ? entity.getKnownMovement() : Vec3.ZERO;
            Solution solution = solve(origin, target, velocity, inherited, speed);
            if (solution != null && clearPath(mc, origin, solution)) { best = solution; bestAngle = angle; aimed = entity; }
        }
        if (best != null) { mc.player.setYRot(best.yaw()); mc.player.setXRot(best.pitch()); }
        return true; // Drawing with bow mode selected suppresses melee tracking even with no bow target.
    }
}
