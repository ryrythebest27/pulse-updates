/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.renderpearl.api.commands.RenderPass
 *  net.minecraft.client.multiplayer.ClientLevel
 *  net.minecraft.client.renderer.WeatherEffectRenderer
 *  net.minecraft.client.renderer.oit.OitStage
 *  net.minecraft.client.renderer.state.level.WeatherRenderState
 *  net.minecraft.world.phys.Vec3
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package ultrafps.mixin;

import com.mojang.renderpearl.api.commands.RenderPass;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.state.level.WeatherRenderState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.UltraFpsConfig;

@Mixin(value={WeatherEffectRenderer.class})
public abstract class WeatherEffectRendererMixin {
    @Inject(method={"extractRenderState"}, at={@At(value="HEAD")}, cancellable=true)
    private void ultrafps$skipExtract(ClientLevel clientLevel, float f, Vec3 vec3, WeatherRenderState weatherRenderState, CallbackInfo callbackInfo) {
        if (UltraFpsConfig.hideWeather) {
            weatherRenderState.reset();
            callbackInfo.cancel();
        }
    }

    @Inject(method={"prepare"}, at={@At(value="HEAD")}, cancellable=true)
    private void ultrafps$skipPrepare(Vec3 vec3, WeatherRenderState weatherRenderState, CallbackInfo callbackInfo) {
        if (UltraFpsConfig.hideWeather) {
            callbackInfo.cancel();
        }
    }

    @Inject(method={"render(Lnet/minecraft/client/renderer/state/level/WeatherRenderState;Lcom/mojang/renderpearl/api/commands/RenderPass;)V"}, at={@At(value="HEAD")}, cancellable=true)
    private void ultrafps$skipRender(WeatherRenderState weatherRenderState, RenderPass renderPass, CallbackInfo callbackInfo) {
        if (UltraFpsConfig.hideWeather) {
            callbackInfo.cancel();
        }
    }

    @Inject(method={"renderOit"}, at={@At(value="HEAD")}, cancellable=true)
    private void ultrafps$skipRenderOit(OitStage oitStage, WeatherRenderState weatherRenderState, RenderPass renderPass, CallbackInfo callbackInfo) {
        if (UltraFpsConfig.hideWeather) {
            callbackInfo.cancel();
        }
    }
}

