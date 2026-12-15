package ultrafps.pulse.combat.mixin;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ultrafps.pulse.combat.MovementModules;
@Mixin(LiquidBlock.class)
public class WaterWalkMixin {
    @Inject(method="getCollisionShape", at=@At("HEAD"), cancellable=true)
    private void pulse$surface(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context, CallbackInfoReturnable<VoxelShape> ci) {
        VoxelShape shape = MovementModules.waterShape(state, level, pos, context);
        if (shape != null) ci.setReturnValue(shape);
    }
}
