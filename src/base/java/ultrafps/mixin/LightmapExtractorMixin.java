/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.renderer.LightmapRenderStateExtractor
 *  net.minecraft.client.renderer.state.LightmapRenderState
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.Unique
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package ultrafps.mixin;

import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.UltraFpsConfig;

@Mixin(value={LightmapRenderStateExtractor.class})
public abstract class LightmapExtractorMixin {
    @Unique
    private static boolean ultrafps$lastFullbright;

    @Inject(method={"extract"}, at={@At(value="TAIL")})
    private void ultrafps$fullbright(LightmapRenderState lightmapRenderState, float f, CallbackInfo callbackInfo) {
        boolean bl = UltraFpsConfig.fullbright;
        if (bl) {
            lightmapRenderState.nightVisionEffectIntensity = 1.0f;
        }
        if (bl != ultrafps$lastFullbright) {
            lightmapRenderState.needsUpdate = true;
            ultrafps$lastFullbright = bl;
        }
    }
}

