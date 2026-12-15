/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.vertex.PoseStack
 *  com.mojang.renderpearl.api.commands.RenderPass
 *  net.minecraft.client.renderer.SkyRenderer
 *  net.minecraft.world.level.MoonPhase
 *  org.joml.Vector4fc
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package ultrafps.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.commands.RenderPass;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.world.level.MoonPhase;
import org.joml.Vector4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.UltraFpsConfig;

@Mixin(value={SkyRenderer.class})
public abstract class SkyRendererMixin {
    @Inject(method={"renderStars"}, at={@At(value="HEAD")}, cancellable=true)
    private void ultrafps$skipStars(RenderPass renderPass, float f, PoseStack poseStack, CallbackInfo callbackInfo) {
        if (UltraFpsConfig.simpleSky) {
            callbackInfo.cancel();
        }
    }

    @Inject(method={"renderSun"}, at={@At(value="HEAD")}, cancellable=true)
    private void ultrafps$skipSun(RenderPass renderPass, float f, PoseStack poseStack, CallbackInfo callbackInfo) {
        if (UltraFpsConfig.hideSunMoon) {
            callbackInfo.cancel();
        }
    }

    @Inject(method={"renderMoon"}, at={@At(value="HEAD")}, cancellable=true)
    private void ultrafps$skipMoon(RenderPass renderPass, MoonPhase moonPhase, float f, PoseStack poseStack, CallbackInfo callbackInfo) {
        if (UltraFpsConfig.hideSunMoon) {
            callbackInfo.cancel();
        }
    }

    @Inject(method={"renderSunriseAndSunset"}, at={@At(value="HEAD")}, cancellable=true)
    private void ultrafps$skipSunrise(RenderPass renderPass, PoseStack poseStack, float f, Vector4fc vector4fc, CallbackInfo callbackInfo) {
        if (UltraFpsConfig.simpleSky) {
            callbackInfo.cancel();
        }
    }
}

