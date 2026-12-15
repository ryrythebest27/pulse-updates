package ultrafps.pulse.combat.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import ultrafps.pulse.combat.ClearScreen;

@Mixin(LightmapRenderStateExtractor.class)
public class ClearScreenLightmapMixin {
    @ModifyExpressionValue(method = "extract", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getEffectBlendFactor(Lnet/minecraft/core/Holder;F)F"))
    private float pulse$darkness(float blend) {
        return ClearScreen.darknessBlocked() ? 0 : blend;
    }
}
