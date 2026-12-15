package ultrafps.pulse.combat.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.combat.ClearScreen;

@Mixin(GameRenderer.class)
public class ClearScreenCameraMixin {
    @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
    private void pulse$hurt(CameraRenderState camera, PoseStack stack, CallbackInfo ci) {
        if (ClearScreen.damageTiltBlocked()) ci.cancel();
    }
    @ModifyExpressionValue(method = "renderLevel", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/state/level/PlayerRenderState;nauseaEffectIntensity:F"))
    private float pulse$nausea(float intensity) {
        return ClearScreen.nauseaBlocked() ? 0 : intensity;
    }
}
