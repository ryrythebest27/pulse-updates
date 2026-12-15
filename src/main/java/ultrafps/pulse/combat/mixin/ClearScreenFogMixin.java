package ultrafps.pulse.combat.mixin;

import net.minecraft.client.renderer.fog.environment.DarknessFogEnvironment;
import net.minecraft.client.renderer.fog.environment.MobEffectFogEnvironment;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ultrafps.pulse.combat.ClearScreen;

@Mixin(MobEffectFogEnvironment.class)
public class ClearScreenFogMixin {
    @Inject(method = "isApplicable", at = @At("HEAD"), cancellable = true)
    private void pulse$darkness(FogType type, Entity entity, CallbackInfoReturnable<Boolean> ci) {
        if ((Object) this instanceof DarknessFogEnvironment && ClearScreen.darknessBlocked()) ci.setReturnValue(false);
    }
}
