package ultrafps.pulse.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

/** Real supported cobweb placement; no inventory fabrication or client-only fake blocks. */
public final class WebPlacement {
    private WebPlacement() {}
    public static int available(Minecraft mc) {
        int count = 0;
        for (int slot = 0; slot < 9; slot++) if (mc.player.getInventory().getItem(slot).is(Items.COBWEB)) count += mc.player.getInventory().getItem(slot).getCount();
        return count;
    }
    public static boolean place(Minecraft mc, BlockPos destination) {
        if (!CombatActions.playing(mc) || mc.player.isUsingItem() || mc.player.containerMenu != mc.player.inventoryMenu || !mc.player.containerMenu.getCarried().isEmpty()) return false;
        if (!mc.level.hasChunkAt(destination) || mc.level.isOutsideBuildHeight(destination) || !mc.level.getWorldBorder().isWithinBounds(destination)
            || !mc.level.getBlockState(destination).canBeReplaced()) return false;
        int slot = -1;
        for (int i = 0; i < 9; i++) if (mc.player.getInventory().getItem(i).is(Items.COBWEB)) { slot = i; break; }
        if (slot < 0) return false;
        Vec3 eye = mc.player.getEyePosition();
        // Prefer the block below; the first cobweb's outline can support the head-height cobweb.
        for (Direction side : new Direction[]{Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.UP}) {
            BlockPos support = destination.relative(side);
            var state = mc.level.getBlockState(support);
            if (state.isAir() || state.canBeReplaced() && !state.is(Blocks.COBWEB) || state.getShape(mc.level, support).isEmpty()) continue;
            Direction face = side.getOpposite();
            Vec3 center = Vec3.atCenterOf(support).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
            if (eye.distanceToSqr(center) > Math.pow(mc.player.blockInteractionRange(), 2)) continue;
            Vec3 inside = center.subtract(face.getStepX() * 0.001, face.getStepY() * 0.001, face.getStepZ() * 0.001);
            BlockHitResult ray = mc.level.clip(new ClipContext(eye, inside, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
            if (ray.getType() != HitResult.Type.BLOCK || !ray.getBlockPos().equals(support)) continue;
            BlockHitResult hit = new BlockHitResult(center, face, support, false);
            var context = new BlockPlaceContext(mc.player, InteractionHand.MAIN_HAND, mc.player.getInventory().getItem(slot), hit);
            if (!context.canPlace() || !context.getClickedPos().equals(destination)) continue;
            int original = mc.player.getInventory().getSelectedSlot();
            float[] aim = CombatActions.angles(eye, center);
            try (CombatActions.Rotation ignored = new CombatActions.Rotation(mc.player, aim[0], aim[1])) {
                mc.player.getInventory().setSelectedSlot(slot);
                ((MiningSelectionAccess) mc.gameMode).pulse$syncSelected();
                return mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit).consumesAction();
            } finally {
                mc.player.getInventory().setSelectedSlot(original);
                ((MiningSelectionAccess) mc.gameMode).pulse$syncSelected();
            }
        }
        return false;
    }
}
