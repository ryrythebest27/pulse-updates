package ultrafps.pulse.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

/** Reachable, visible interactions with real hotbar items and selection restoration. */
public final class BlockActions {
    private BlockActions() {}
    public static boolean ready(Minecraft mc) {
        return CombatActions.playing(mc) && !mc.player.isUsingItem() && mc.player.containerMenu == mc.player.inventoryMenu
            && mc.player.containerMenu.getCarried().isEmpty() && !mc.player.isShiftKeyDown();
    }
    public static int slot(Minecraft mc, Item item) {
        for (int i = 0; i < 9; i++) if (mc.player.getInventory().getItem(i).is(item)) return i;
        return -1;
    }
    public static boolean usablePosition(Minecraft mc, BlockPos pos) {
        return mc.level.hasChunkAt(pos) && !mc.level.isOutsideBuildHeight(pos) && mc.level.getWorldBorder().isWithinBounds(pos);
    }
    public static BlockHitResult face(Minecraft mc, BlockPos pos) {
        if (!usablePosition(mc, pos)) return null;
        for (Direction face : Direction.values()) {
            Vec3 point = Vec3.atCenterOf(pos).add(face.getStepX() * .5, face.getStepY() * .5, face.getStepZ() * .5);
            if (mc.player.getEyePosition().distanceToSqr(point) > Math.pow(mc.player.blockInteractionRange(), 2)) continue;
            Vec3 inside = point.subtract(face.getStepX() * .002, face.getStepY() * .002, face.getStepZ() * .002);
            BlockHitResult ray = mc.level.clip(new ClipContext(mc.player.getEyePosition(), inside, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
            if (ray.getType() == HitResult.Type.BLOCK && ray.getBlockPos().equals(pos) && ray.getDirection() == face)
                return new BlockHitResult(point, face, pos, false);
        }
        return null;
    }
    public static BlockHitResult placement(Minecraft mc, BlockPos destination, int slot) {
        if (slot < 0 || !usablePosition(mc, destination) || !mc.level.getBlockState(destination).canBeReplaced()
            || !mc.level.getFluidState(destination).isEmpty()) return null;
        for (Direction direction : new Direction[]{Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.UP}) {
            BlockPos support = destination.relative(direction); var state = mc.level.getBlockState(support);
            if (!state.isCollisionShapeFullBlock(mc.level, support) || state.hasBlockEntity() || state.is(Blocks.RESPAWN_ANCHOR)
                || state.is(Blocks.CRAFTING_TABLE) || state.is(Blocks.NOTE_BLOCK)) continue;
            Direction face = direction.getOpposite();
            Vec3 point = Vec3.atCenterOf(support).add(face.getStepX() * .5, face.getStepY() * .5, face.getStepZ() * .5);
            if (mc.player.getEyePosition().distanceToSqr(point) > Math.pow(mc.player.blockInteractionRange(), 2)) continue;
            var ray = mc.level.clip(new ClipContext(mc.player.getEyePosition(), point.subtract(face.getStepX() * .002, face.getStepY() * .002, face.getStepZ() * .002), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
            if (ray.getType() != HitResult.Type.BLOCK || !ray.getBlockPos().equals(support) || ray.getDirection() != face) continue;
            var hit = new BlockHitResult(point, face, support, false);
            var context = new BlockPlaceContext(mc.player, InteractionHand.MAIN_HAND, mc.player.getInventory().getItem(slot), hit);
            if (context.canPlace() && context.getClickedPos().equals(destination) && mc.level.noCollision(mc.player, new AABB(destination))
                && mc.level.getEntities((net.minecraft.world.entity.Entity)null, new AABB(destination), e -> e.blocksBuilding).isEmpty()) return hit;
        }
        return null;
    }
    public static boolean use(Minecraft mc, int slot, BlockHitResult hit) {
        if (!ready(mc) || slot < 0 || hit == null) return false;
        int original = mc.player.getInventory().getSelectedSlot();
        float[] aim = CombatActions.angles(mc.player.getEyePosition(), hit.getLocation());
        try (CombatActions.Rotation rotation = new CombatActions.Rotation(mc.player, aim[0], aim[1])) {
            mc.player.getInventory().setSelectedSlot(slot);
            ((MiningSelectionAccess)mc.gameMode).pulse$syncSelected();
            return mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit).consumesAction();
        } finally {
            mc.player.getInventory().setSelectedSlot(original);
            ((MiningSelectionAccess)mc.gameMode).pulse$syncSelected();
        }
    }
    public static boolean place(Minecraft mc, BlockPos destination, int slot) { return use(mc, slot, placement(mc, destination, slot)); }
}
