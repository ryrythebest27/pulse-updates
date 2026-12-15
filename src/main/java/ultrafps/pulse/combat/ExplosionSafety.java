package ultrafps.pulse.combat;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.*;

/** Damage budget uses known armor, with no shield, enchantment, resistance or totem discount. */
public final class ExplosionSafety {
    private ExplosionSafety() {}
    public static double rawDamage(double distance, double power, double exposure, Difficulty difficulty) {
        if (distance > power * 2 || difficulty == Difficulty.PEACEFUL) return 0;
        double impact = (1 - distance / (power * 2)) * exposure;
        double raw = Math.floor((impact * impact + impact) * .5 * 7 * power * 2 + 1);
        return switch (difficulty) { case EASY -> Math.min(raw / 2 + 1, raw); case HARD -> raw * 1.5; default -> raw; };
    }
    public static double damage(Minecraft mc, Vec3 center, double power, Player player, BlockPos removed) {
        double distance = player.position().distanceTo(center);
        if (distance > power * 2) return 0;
        // Anchor blocks are removed BEFORE their explosion; never count the anchor as cover.
        BlockGetter terrain = new BlockGetter() {
            public BlockEntity getBlockEntity(BlockPos p) { return p.equals(removed) ? null : mc.level.getBlockEntity(p); }
            public BlockState getBlockState(BlockPos p) {
                BlockState state = mc.level.getBlockState(p);
                return p.equals(removed) ? Blocks.AIR.defaultBlockState() : state;
            }
            public FluidState getFluidState(BlockPos p) { return getBlockState(p).getFluidState(); }
            public int getHeight() { return mc.level.getHeight(); }
            public int getMinY() { return mc.level.getMinY(); }
        };
        AABB bb = player.getBoundingBox();
        double xs = 1 / (bb.getXsize() * 2 + 1), ys = 1 / (bb.getYsize() * 2 + 1), zs = 1 / (bb.getZsize() * 2 + 1);
        double xo = (1 - Math.floor(1 / xs) * xs) / 2, zo = (1 - Math.floor(1 / zs) * zs) / 2;
        int visible = 0, samples = 0;
        for (double x = 0; x <= 1; x += xs) for (double y = 0; y <= 1; y += ys) for (double z = 0; z <= 1; z += zs) {
            Vec3 point = new Vec3(bb.minX + x * bb.getXsize() + xo, bb.minY + y * bb.getYsize(), bb.minZ + z * bb.getZsize() + zo);
            if (terrain.clip(new ClipContext(point, center, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS) visible++;
            samples++;
        }
        return rawDamage(distance, power, (double)visible / samples, mc.level.getDifficulty());
    }
    public static boolean withinBudget(double damage, double health, double maxDamage, double floor) {
        return Double.isFinite(damage) && damage <= maxDamage && health - damage >= Math.max(1, floor);
    }
    public static double afterArmor(double raw, double armor, double toughness) {
        double effective = Math.max(armor * .2, Math.min(20, armor - raw / (2 + toughness / 4)));
        return raw * (1 - effective / 25);
    }
    public static boolean safe(Minecraft mc, Vec3 center, double power, BlockPos removed, double maxDamage, double floor) {
        // Vanilla removes crystals hit by an explosion without creating secondary explosions.
        Set<Player> protectedPlayers = new LinkedHashSet<>(); protectedPlayers.add(mc.player); protectedPlayers.addAll(mc.level.players());
        for (Player player : protectedPlayers) {
            boolean self = player == mc.player;
            if (!self && !Friends.isFriend(player) && !mc.player.isAlliedTo(player)) continue;
            double sum = afterArmor(damage(mc, center, power, player, removed), player.getArmorValue(), player.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
            if (!withinBudget(sum, player.getHealth() + player.getAbsorptionAmount(), self ? maxDamage : Math.min(maxDamage, 2), floor)) return false;
        }
        return true;
    }
}
