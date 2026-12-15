/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.particle.Particle
 *  net.minecraft.client.particle.ParticleEngine
 *  net.minecraft.client.particle.ParticleGroup
 *  net.minecraft.client.particle.ParticleRenderType
 *  org.spongepowered.asm.mixin.Final
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.Shadow
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package ultrafps.mixin;

import java.util.Map;
import java.util.Queue;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.ParticleRenderType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.UltraFpsConfig;

@Mixin(value={ParticleEngine.class})
public abstract class ParticleEngineMixin {
    @Shadow
    @Final
    private Map<ParticleRenderType, ParticleGroup<?>> particles;
    @Shadow
    @Final
    private Queue<Particle> particlesToAdd;

    @Inject(method={"add"}, at={@At(value="HEAD")}, cancellable=true)
    private void ultrafps$capParticles(Particle particle, CallbackInfo callbackInfo) {
        int n = UltraFpsConfig.particleCap;
        if (n >= 1000) {
            return;
        }
        if (n <= 0) {
            callbackInfo.cancel();
            return;
        }
        int n2 = this.particlesToAdd.size();
        if (n2 >= n) {
            callbackInfo.cancel();
            return;
        }
        for (ParticleGroup<?> particleGroup : this.particles.values()) {
            if ((n2 += particleGroup.size()) < n) continue;
            callbackInfo.cancel();
            return;
        }
    }
}

