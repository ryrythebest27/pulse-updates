/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.vertex.PoseStack
 *  net.minecraft.client.renderer.ScreenEffectRenderer
 *  net.minecraft.client.renderer.SubmitNodeCollector
 *  net.minecraft.client.renderer.state.level.PlayerRenderState$WaterOverlay
 *  net.minecraft.client.renderer.texture.TextureAtlasSprite
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.Unique
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package ultrafps.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.UltraFpsConfig;
import ultrafps.pulse.mods.PvpMods;

@Mixin(value={ScreenEffectRenderer.class})
public abstract class ScreenEffectRendererMixin {
    @Unique
    private static final ThreadLocal<Boolean> pulse$lowered = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Inject(method={"submitWater"}, at={@At(value="HEAD")}, cancellable=true)
    private static void ultrafps$skipWater(PlayerRenderState.WaterOverlay waterOverlay, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CallbackInfo callbackInfo) {
        if (UltraFpsConfig.hideWaterOverlay) {
            callbackInfo.cancel();
        }
    }

    @Inject(method={"submitFire"}, at={@At(value="HEAD")}, cancellable=true)
    private static void ultrafps$skipFire(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, TextureAtlasSprite textureAtlasSprite, CallbackInfo callbackInfo) {
        if (UltraFpsConfig.hideFireOverlay) {
            callbackInfo.cancel();
            return;
        }
        float f = PvpMods.lowFireOffset();
        if (f > 0.0f) {
            poseStack.pushPose();
            poseStack.translate(0.0f, -f, 0.0f);
            pulse$lowered.set(Boolean.TRUE);
        }
    }

    @Inject(method={"submitFire"}, at={@At(value="RETURN")})
    private static void pulse$lowFireEnd(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, TextureAtlasSprite textureAtlasSprite, CallbackInfo callbackInfo) {
        if (pulse$lowered.get().booleanValue()) {
            poseStack.popPose();
            pulse$lowered.set(Boolean.FALSE);
        }
    }
}

