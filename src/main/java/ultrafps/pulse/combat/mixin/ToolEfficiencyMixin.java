package ultrafps.pulse.combat.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ultrafps.pulse.combat.AutoTool;

@Mixin(Player.class)
public abstract class ToolEfficiencyMixin {
    @Inject(method = "getDestroySpeed", at = @At("RETURN"), cancellable = true)
    private void pulse$toolEfficiency(BlockState state, CallbackInfoReturnable<Float> ci) {
        ci.setReturnValue(AutoTool.adjustSpeed((Player)(Object)this, state, ci.getReturnValue()));
    }
}
