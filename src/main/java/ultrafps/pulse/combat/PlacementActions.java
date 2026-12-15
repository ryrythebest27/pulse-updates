package ultrafps.pulse.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class PlacementActions {
    private static LocalPlayer owner;
    private static int lastScaffold = -100;
    private static int lastTrap = -100;
    private static int lastPlacement = -100;

    private PlacementActions() {}

    private static boolean ready(Minecraft mc) {
        if (!CombatActions.playing(mc) || mc.player.isUsingItem()
            || mc.player.containerMenu != mc.player.inventoryMenu || !mc.player.containerMenu.getCarried().isEmpty()) return false;
        if (owner != mc.player) {
            owner = mc.player;
            lastScaffold = lastTrap = lastPlacement = -100;
        }
        return lastPlacement != mc.player.tickCount;
    }

    public static void scaffold(Minecraft mc) {
        if (!ready(mc) || mc.player.tickCount - lastScaffold < CombatModules.scaffold.delay.i()) return;
        BlockPos below = BlockPos.containing(mc.player.getX(), mc.player.getY() - 0.1, mc.player.getZ());
        if (place(mc, below)) lastScaffold = mc.player.tickCount;
    }

    public static void trap(Minecraft mc) {
        if (!ready(mc) || mc.player.tickCount - lastTrap < CombatModules.trap.delay.i()) return;
        Player target = (Player) CombatActions.target(mc, CombatModules.trap.range.v, 360, 0);
        if (target == null) return;
        BlockPos feet = target.blockPosition();
        // Build the ring from the ground up so each higher block has support.
        for (int height = 0; height <= 1; height++) {
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                if (place(mc, feet.above(height).relative(direction))) {
                    lastTrap = mc.player.tickCount;
                    return;
                }
            }
        }
        if (CombatModules.trap.roof.v && place(mc, feet.above(2))) lastTrap = mc.player.tickCount;
    }

    private static boolean place(Minecraft mc, BlockPos destination) {
        if (mc.level.isOutsideBuildHeight(destination) || !mc.level.getWorldBorder().isWithinBounds(destination)
            || !mc.level.getBlockState(destination).canBeReplaced()) return false;
        int slot = blockSlot(mc);
        if (slot < 0) return false;
        Vec3 eye = mc.player.getEyePosition();
        double range = mc.player.blockInteractionRange();
        for (Direction side : Direction.values()) {
            BlockPos support = destination.relative(side);
            BlockState supportingState = mc.level.getBlockState(support);
            if (supportingState.isAir() || supportingState.getCollisionShape(mc.level, support).isEmpty()) continue;
            Direction face = side.getOpposite();
            Vec3 faceCenter = Vec3.atCenterOf(support).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
            if (eye.distanceToSqr(faceCenter) > range * range) continue;
            Vec3 insideFace = faceCenter.subtract(face.getStepX() * 0.001, face.getStepY() * 0.001, face.getStepZ() * 0.001);
            BlockHitResult ray = mc.level.clip(new ClipContext(eye, insideFace, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
            if (ray.getType() != HitResult.Type.BLOCK || !ray.getBlockPos().equals(support) || ray.getDirection() != face) continue;
            BlockHitResult hit = new BlockHitResult(faceCenter, face, support, false);
            ItemStack stack = mc.player.getInventory().getItem(slot);
            BlockPlaceContext context = new BlockPlaceContext(mc.player, InteractionHand.MAIN_HAND, stack, hit);
            if (!context.canPlace() || !context.getClickedPos().equals(destination)) continue;
            BlockState state = ((BlockItem) stack.getItem()).getBlock().defaultBlockState();
            if (!mc.level.isUnobstructed(state, destination, net.minecraft.world.phys.shapes.CollisionContext.empty())) continue;
            int originalSlot = mc.player.getInventory().getSelectedSlot();
            float[] aim = CombatActions.angles(eye, faceCenter);
            lastPlacement = mc.player.tickCount;
            try (CombatActions.Rotation ignored = new CombatActions.Rotation(mc.player, aim[0], aim[1])) {
                mc.player.getInventory().setSelectedSlot(slot);
                mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
            } finally {
                CombatActions.select(mc.player, originalSlot);
            }
            return true;
        }
        return false;
    }

    private static int blockSlot(Minecraft mc) {
        int selected = mc.player.getInventory().getSelectedSlot();
        for (int offset = 0; offset < 9; offset++) {
            int slot = (selected + offset) % 9;
            ItemStack stack = mc.player.getInventory().getItem(slot);
            if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem item) || item.getBlock() instanceof FallingBlock) continue;
            if (item.getBlock().defaultBlockState().isCollisionShapeFullBlock(mc.level, mc.player.blockPosition())) return slot;
        }
        return -1;
    }
}
