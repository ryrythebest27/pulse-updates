/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.renderer.entity.EntityRenderer
 *  net.minecraft.client.renderer.entity.state.EntityRenderState
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.player.Player
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package ultrafps.mixin;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.UltraFps;
import ultrafps.UltraFpsConfig;
import ultrafps.pulse.mods.EspMods;
import ultrafps.pulse.mods.PvpMods;

@Mixin(value={EntityRenderer.class})
public abstract class EntityRendererMixin {
    @Inject(method={"extractRenderState(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;F)V"}, at={@At(value="TAIL")})
    private void ultrafps$entityExtras(Entity entity, EntityRenderState entityRenderState, float f, CallbackInfo callbackInfo) {
        int n;
        if (UltraFpsConfig.hideEntityFire) {
            entityRenderState.displayFireAnimation = false;
        }
        if (UltraFpsConfig.hideGlowOutlines) {
            entityRenderState.outlineColor = 0;
        }
        if ((n = EspMods.glowColor(entity)) != 0) {
            entityRenderState.outlineColor = n;
        }
    }

    @Inject(method={"extractNameTags(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;FDD)V"}, at={@At(value="TAIL")})
    private void ultrafps$cullFarNameTags(Entity entity, EntityRenderState entityRenderState, float f, double d, double d2, CallbackInfo callbackInfo) {
        if (entityRenderState.nameTag != null && entity instanceof Player) {
            entityRenderState.nameTag = PvpMods.decorateNametag(entity, entityRenderState.nameTag);
        }
        if (entityRenderState.nameTag != null && !(entity instanceof Player) && entityRenderState.distanceToCameraSq > UltraFps.nameTagDistSq) {
            entityRenderState.nameTag = null;
            entityRenderState.scoreText = null;
        }
    }
}

