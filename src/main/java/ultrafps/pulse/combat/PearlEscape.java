package ultrafps.pulse.combat;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

public final class PearlEscape {
    private PearlEscape() {}
    public record Throw(float yaw, float pitch, Vec3 landing, double score) {}
    public static int availableSlot(Minecraft mc) {
        for (int i = 0; i < 9; i++) {
            var stack = mc.player.getInventory().getItem(i);
            if (stack.is(Items.ENDER_PEARL) && !mc.player.getCooldowns().isOnCooldown(stack)) return i;
        }
        return -1;
    }
    public static Throw choose(Minecraft mc, Player threat, double distance) {
        Vec3 away = mc.player.position().subtract(threat.position()).multiply(1, 0, 1);
        if (away.lengthSqr() < .1) away = mc.player.getViewVector(1).scale(-1).multiply(1, 0, 1);
        if (away.lengthSqr() < .1) away = new Vec3(0, 0, 1);
        float baseYaw = CombatActions.angles(Vec3.ZERO, away)[0];
        var profile = new ProjectilePreview.Profile(1.5, .03, 0, true, true, 1);
        Vec3 origin = mc.player.getEyePosition().add(0, -.1, 0);
        var entities = mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(distance + 4));
        Throw best = null;
        for (float offset : new float[]{0, 45, -45, 90, -90, 135, -135, 180}) for (float pitch : new float[]{10, 20, 30, 40}) {
            float yaw = baseYaw + offset;
            Vec3 velocity = ProjectilePreview.launch(pitch, yaw, profile, mc.player.getKnownMovement(), mc.player.onGround());
            var path = UtilityModules.projectiles.simulate(mc, origin, velocity, profile, entities);
            if (!path.hit() || path.entity() || path.points().size() < 2) continue;
            List<Vec3> points = path.points(); Vec3 end = points.getLast();
            double length = end.subtract(mc.player.position()).horizontalDistance();
            if (length < 3 || length > distance + 2) continue;
            BlockHitResult hit = mc.level.clip(new ClipContext(points.get(points.size() - 2), end.add(0, -.02, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
            if (hit.getType() != HitResult.Type.BLOCK || hit.getDirection() != Direction.UP) continue;
            Vec3 landing = end.add(0, .03, 0);
            AABB body = mc.player.getBoundingBox().move(landing.subtract(mc.player.position())).inflate(.05, 0, .05);
            if (!mc.level.noCollision(mc.player, body) || !mc.level.getWorldBorder().isWithinBounds(BlockPos.containing(landing))) continue;
            boolean hazardous = false;
            for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(body.minX, body.minY - .08, body.minZ), BlockPos.containing(body.maxX, body.maxY, body.maxZ))) {
                var state = mc.level.getBlockState(pos);
                if (!mc.level.hasChunkAt(pos) || !state.getFluidState().isEmpty() || state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE)
                    || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CACTUS) || state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE)
                    || state.is(Blocks.POWDER_SNOW) || state.is(Blocks.COBWEB) || state.is(Blocks.SWEET_BERRY_BUSH)) hazardous = true;
            }
            if (hazardous) continue;
            double score = -Math.abs(distance - length) + Math.cos(Math.toRadians(offset)) * 2 - path.points().size() * .05;
            if (best == null || score > best.score()) best = new Throw(yaw, pitch, landing, score);
        }
        return best;
    }
    public static boolean attempt(Minecraft mc, Player threat, double distance) {
        if (!CombatActions.playing(mc) || mc.player.isUsingItem() || availableSlot(mc) < 0) return false;
        Throw aim = choose(mc, threat, distance);
        return aim != null && throwPearl(mc, aim);
    }
    public static Throw returnTo(Minecraft mc, Vec3 safe) {
        if (!BlockActions.ready(mc) || availableSlot(mc) < 0 || mc.player.getHealth() <= 5) return null;
        float base = CombatActions.angles(mc.player.getEyePosition(), safe.add(0, .1, 0))[0];
        var profile = new ProjectilePreview.Profile(1.5, .03, 0, true, true, 1);
        var entities = mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(40));
        Throw best = null;
        for (float offset : new float[]{0, -10, 10, -20, 20}) for (float pitch : new float[]{-85, -75, -60, -45, -30, -15, 0, 15, 30}) {
            float yaw = base + offset;
            var path = UtilityModules.projectiles.simulate(mc, mc.player.getEyePosition().add(0, -.1, 0), ProjectilePreview.launch(pitch, yaw, profile, mc.player.getKnownMovement(), mc.player.onGround()), profile, entities);
            if (!path.hit() || path.entity() || path.points().size() < 2) continue;
            Vec3 end = path.points().getLast();
            if (end.distanceToSqr(safe) > 10*10 || end.y < safe.y - 3) continue;
            var ray = mc.level.clip(new ClipContext(path.points().get(path.points().size()-2), end.add(0,-.02,0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
            if (ray.getType()!=HitResult.Type.BLOCK || ray.getDirection()!=Direction.UP) continue;
            Vec3 landing=end.add(0,.03,0);
            AABB body=mc.player.getBoundingBox().move(landing.subtract(mc.player.position())).inflate(.05,0,.05);
            if(!mc.level.noCollision(mc.player,body)||!mc.level.getWorldBorder().isWithinBounds(BlockPos.containing(landing)))continue;
            boolean unsafe=false;
            for(BlockPos pos:BlockPos.betweenClosed(BlockPos.containing(body.minX,body.minY-.08,body.minZ),BlockPos.containing(body.maxX,body.maxY,body.maxZ))){
                var state=mc.level.getBlockState(pos);
                if(!mc.level.hasChunkAt(pos)||!state.getFluidState().isEmpty()||state.is(Blocks.FIRE)||state.is(Blocks.SOUL_FIRE)||state.is(Blocks.MAGMA_BLOCK)||state.is(Blocks.CAMPFIRE)||state.is(Blocks.SOUL_CAMPFIRE)||state.is(Blocks.CACTUS)||state.is(Blocks.COBWEB)||state.is(Blocks.POWDER_SNOW))unsafe=true;
            }
            if(unsafe)continue;
            double score=-end.distanceTo(safe)-path.points().size()*.03;
            if(best==null||score>best.score())best=new Throw(yaw,pitch,landing,score);
        }
        return best;
    }
    public static boolean throwPearl(Minecraft mc, Throw aim) {
        if (!CombatActions.playing(mc) || mc.player.isUsingItem() || mc.player.containerMenu != mc.player.inventoryMenu
            || !mc.player.containerMenu.getCarried().isEmpty() || mc.player.getHealth() <= 5) return false;
        int slot = availableSlot(mc);
        if (slot < 0) return false;
        if (aim == null) return false;
        int original = mc.player.getInventory().getSelectedSlot();
        try (CombatActions.Rotation rotation = new CombatActions.Rotation(mc.player, aim.yaw(), aim.pitch())) {
            mc.player.getInventory().setSelectedSlot(slot);
            ((MiningSelectionAccess)mc.gameMode).pulse$syncSelected();
            return mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND).consumesAction();
        } finally {
            mc.player.getInventory().setSelectedSlot(original);
            ((MiningSelectionAccess)mc.gameMode).pulse$syncSelected();
        }
    }
}
