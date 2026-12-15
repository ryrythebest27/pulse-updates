package ultrafps.pulse.combat.mixin;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import ultrafps.pulse.combat.FunModules;
@Mixin(LivingEntity.class)
public class FunMovementMixin {
    @Shadow private int noJumpDelay;
    @Inject(method="maxUpStep",at=@At("RETURN"),cancellable=true)
    private void pulse$step(CallbackInfoReturnable<Float> ci){
        if((Object)this instanceof LocalPlayer p)ci.setReturnValue(FunModules.stepHeight(p,ci.getReturnValue()));
    }
    @Inject(method="aiStep",at=@At("HEAD"))
    private void pulse$hop(CallbackInfo ci){
        if((Object)this instanceof LocalPlayer p&&p.onGround()&&FunModules.autoJump(p))noJumpDelay=0;
    }
}
