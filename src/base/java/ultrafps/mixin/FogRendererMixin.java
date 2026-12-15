/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Camera
 *  net.minecraft.client.DeltaTracker
 *  net.minecraft.client.multiplayer.ClientLevel
 *  net.minecraft.client.renderer.fog.FogData
 *  net.minecraft.client.renderer.fog.FogRenderer
 *  net.minecraft.world.effect.MobEffects
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.level.material.FogType
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.Shadow
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
 */
package ultrafps.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ultrafps.UltraFpsConfig;

@Mixin(value={FogRenderer.class})
public abstract class FogRendererMixin {
    @Shadow
    private FogType getFogType(Camera camera) {
        throw new AssertionError();
    }

    @Inject(method={"setupFog"}, at={@At(value="RETURN")})
    private void ultrafps$noFog(Camera camera, int n, DeltaTracker deltaTracker, float f, ClientLevel clientLevel, CallbackInfoReturnable<FogData> callbackInfoReturnable) {
        float f2;
        LivingEntity livingEntity;
        if (!UltraFpsConfig.noFog) {
            return;
        }
        FogType fogType = this.getFogType(camera);
        if (fogType != FogType.NONE && fogType != FogType.ATMOSPHERIC) {
            return;
        }
        Entity entity = camera.entity();
        if (entity instanceof LivingEntity && ((livingEntity = (LivingEntity)entity).hasEffect(MobEffects.BLINDNESS) || livingEntity.hasEffect(MobEffects.DARKNESS))) {
            return;
        }
        FogData fogData = callbackInfoReturnable.getReturnValue();
        fogData.environmentalStart = f2 = 1000000.0f;
        fogData.environmentalEnd = f2;
        fogData.renderDistanceStart = f2;
        fogData.renderDistanceEnd = f2;
    }
}

