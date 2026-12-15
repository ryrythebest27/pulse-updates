package ultrafps.pulse.combat;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;
import ultrafps.pulse.gfx.Draw;
import ultrafps.pulse.gfx.Projector;

public final class ProjectilePreview extends Module implements Pulse.Overlay {
    public final Setting.Color color = color("color", "Path color", "Color for the predicted flight path.", 0xff55ddff);
    public final Setting.Num ticks = num("ticks", "Prediction length", "Maximum simulated flight time. Stops at collisions or unloaded terrain.", 100, 20, 160, 10, " ticks");
    public final Setting.Bool labels = bool("labels", "Landing label", "Show the estimated landing distance and collision target.", true);
    private List<Path> paths = List.of();
    private final float[] a = new float[3], b = new float[3];
    private long lastUpdate;
    public record Profile(double speed, double gravity, double pitchOffset, boolean thrown, boolean inheritMovement, int count) {}
    public record Path(List<Vec3> points, boolean hit, boolean entity, String target) {}
    public ProjectilePreview() { super("projectilepreview", "Projectile Preview", "Estimated paths for drawn bows, loaded arrow crossbows, pearls, snowballs, eggs and thrown potions. Includes gravity, water drag and visible entity collisions. Random spread and moving targets can change the landing.", Items.ENDER_PEARL, false, -1, Cat.PVP, Cat.SURVIVAL); }
    public static Profile profile(Minecraft mc, ItemStack stack) {
        if (stack.is(Items.BOW)) {
            if (!mc.player.isUsingItem() || mc.player.getUseItem() != stack) return null;
            double speed = BowItem.getPowerForTime(mc.player.getTicksUsingItem()) * 3;
            return speed >= 0.3 ? new Profile(speed, 0.05, 0, false, true, 1) : null;
        }
        if (stack.is(Items.CROSSBOW)) {
            ChargedProjectiles loaded = stack.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
            return !loaded.isEmpty() && !loaded.contains(Items.FIREWORK_ROCKET) ? new Profile(3.15, 0.05, 0, false, false, Math.min(3, loaded.size())) : null;
        }
        if (stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION)) return new Profile(0.5, 0.05, -20, true, true, 1);
        if (stack.is(Items.ENDER_PEARL) || stack.is(Items.SNOWBALL) || stack.is(Items.EGG)) return new Profile(1.5, 0.03, 0, true, true, 1);
        return null;
    }
    public static Vec3 launch(double pitch, double yaw, Profile profile, Vec3 movement, boolean grounded) {
        double p = Math.toRadians(pitch), y = Math.toRadians(yaw);
        if (!profile.inheritMovement()) movement = Vec3.ZERO;
        return new Vec3(-Math.sin(y) * Math.cos(p), -Math.sin(Math.toRadians(pitch + profile.pitchOffset())), Math.cos(y) * Math.cos(p))
            .normalize().scale(profile.speed()).add(movement.x, grounded ? 0 : movement.y, movement.z);
    }
    public static Vec3 advanceVelocity(Vec3 velocity, Profile profile, boolean water) {
        double drag = water ? (profile.thrown() ? 0.8 : 0.6) : 0.99;
        // Throwable projectiles apply gravity before drag/movement; arrows apply it after movement.
        return profile.thrown() ? velocity.add(0, -profile.gravity(), 0).scale(drag) : velocity.scale(drag).add(0, -profile.gravity(), 0);
    }
    public Path simulate(Minecraft mc, Vec3 origin, Vec3 velocity, Profile profile, List<Entity> entities) {
        List<Vec3> points = new ArrayList<>(); points.add(origin);
        Vec3 position = origin;
        for (int tick = 0; tick < ticks.i(); tick++) {
            if (!mc.level.hasChunkAt(BlockPos.containing(position)) || mc.level.isOutsideBuildHeight(BlockPos.containing(position))) break;
            boolean water = mc.level.getFluidState(BlockPos.containing(position)).is(FluidTags.WATER);
            if (profile.thrown()) velocity = advanceVelocity(velocity, profile, water);
            Vec3 end = position.add(velocity);
            // Check short subsegments so an unloaded gap is never treated as empty terrain.
            boolean loaded = true;
            for (int part = 1, parts = Math.max(1, (int) Math.ceil(velocity.length())); part <= parts; part++) {
                if (!mc.level.hasChunkAt(BlockPos.containing(position.lerp(end, (double) part / parts)))) { loaded = false; break; }
            }
            if (!loaded) break;
            BlockHitResult block = mc.level.clip(new ClipContext(position, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
            Vec3 hit = block.getType() == HitResult.Type.BLOCK ? block.getLocation() : null;
            double nearest = hit == null ? position.distanceToSqr(end) + 0.0001 : position.distanceToSqr(hit);
            Entity target = null;
            for (Entity candidate : entities) {
                if (candidate == mc.player || !candidate.isAlive() || !candidate.isPickable() || candidate.isSpectator() || candidate.isPassengerOfSameVehicle(mc.player)) continue;
                AABB box = candidate.getBoundingBox().inflate(0.3);
                Vec3 point = box.contains(position) ? position : box.clip(position, end).orElse(null);
                if (point != null && position.distanceToSqr(point) < nearest) { nearest = position.distanceToSqr(point); hit = point; target = candidate; }
            }
            if (hit != null) { points.add(hit); return new Path(List.copyOf(points), true, target != null, target == null ? "Landing" : target.getName().getString()); }
            position = end; points.add(position);
            if (origin.distanceToSqr(position) > 160 * 160) break;
            if (!profile.thrown()) velocity = advanceVelocity(velocity, profile, water);
        }
        return new Path(List.copyOf(points), false, false, "End of preview");
    }
    @Override public void frame(Minecraft mc) {
        if (!CombatActions.playing(mc)) { paths = List.of(); return; }
        long now = System.nanoTime();
        if (now - lastUpdate < 25_000_000) return;
        lastUpdate = now;
        ItemStack held = mc.player.isUsingItem() ? mc.player.getUseItem() : mc.player.getMainHandItem();
        Profile profile = profile(mc, held);
        if (profile == null && !mc.player.isUsingItem()) profile = profile(mc, mc.player.getOffhandItem());
        if (profile == null) { paths = List.of(); return; }
        Vec3 origin = mc.player.getEyePosition().add(0, -0.1, 0);
        List<Entity> candidates = mc.level.getEntities(mc.player, new AABB(origin, origin).inflate(160), Entity::isPickable);
        List<Path> next = new ArrayList<>();
        for (int i = 0; i < profile.count(); i++) {
            Vec3 velocity = launch(mc.player.getXRot(), mc.player.getYRot(), profile, mc.player.getKnownMovement(), mc.player.onGround());
            if (i > 0) {
                // Crossbow spread rotates around the shooter's local up axis, including when tilted.
                double angle = Math.toRadians(i == 1 ? -10 : 10);
                Vec3 axis = mc.player.getUpVector(1);
                velocity = velocity.scale(Math.cos(angle)).add(axis.cross(velocity).scale(Math.sin(angle)))
                    .add(axis.scale(axis.dot(velocity) * (1 - Math.cos(angle))));
            }
            next.add(simulate(mc, origin, velocity, profile, candidates));
        }
        paths = List.copyOf(next);
    }
    @Override public void overlay(Draw draw, Minecraft mc, float width, float height) {
        if (!CombatActions.playing(mc)) return;
        for (Path path : paths) {
            int tint = path.entity() ? 0xffffb347 : color.get();
            for (int i = 1; i < path.points().size(); i++) {
                Vec3 from = path.points().get(i - 1), to = path.points().get(i);
                if (Projector.project(from.x, from.y, from.z, a) && Projector.project(to.x, to.y, to.z, b)) {
                    draw.line(a[0], a[1], b[0], b[1], 3, (tint & 0xffffff) | 0x44000000);
                    draw.line(a[0], a[1], b[0], b[1], 1, tint);
                }
            }
            if (path.points().isEmpty() || !path.hit()) continue;
            Vec3 end = path.points().getLast();
            if (!Projector.project(end.x, end.y, end.z, a)) continue;
            float x = a[0], y = a[1];
            draw.outline(x - 4, y - 4, x + 4, y + 4, 1, tint);
            if (labels.v && x > 30 && x < width - 30 && y > 20 && y < height - 15)
                draw.textCentered("~ " + path.target() + "  " + Math.round(mc.player.getEyePosition().distanceTo(end)) + "m", x, y + 8, tint, true);
        }
    }
    @Override protected void onDisable() { paths = List.of(); lastUpdate = 0; }
}
