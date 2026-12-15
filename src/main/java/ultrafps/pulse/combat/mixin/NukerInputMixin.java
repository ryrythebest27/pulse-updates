package ultrafps.pulse.combat.mixin;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.combat.CombatModules;
@Mixin(Minecraft.class)
public abstract class NukerInputMixin {
    @Inject(method="continueAttack",at=@At("HEAD"),cancellable=true)
    private void pulse$nukerOwnsMining(boolean held,CallbackInfo ci) {
        if(CombatModules.nuker!=null && CombatModules.nuker.ownsMiningInput((Minecraft)(Object)this)) ci.cancel();
    }
}
