package ultrafps.pulse.combat.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.gen.Invoker;
import ultrafps.pulse.combat.AutoTool;
import ultrafps.pulse.combat.MiningSelectionAccess;

@Mixin(MultiPlayerGameMode.class)
public abstract class AutoToolMixin implements MiningSelectionAccess {
    @Shadow @Final private Minecraft minecraft;
    @Invoker("ensureHasSentCarriedItem") public abstract void pulse$syncSelected();
    @WrapMethod(method = {"startDestroyBlock", "continueDestroyBlock"})
    private boolean pulse$tool(BlockPos pos, Direction direction, Operation<Boolean> original) {
        try (AutoTool.Selection selection = AutoTool.select(minecraft, pos)) { return original.call(pos, direction); }
    }
}
