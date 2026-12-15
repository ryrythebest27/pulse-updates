/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.renderer.culling.Frustum
 *  net.minecraft.client.renderer.entity.EntityRenderDispatcher
 *  net.minecraft.world.entity.Display
 *  net.minecraft.world.entity.Display$TextDisplay
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.ExperienceOrb
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.decoration.ArmorStand
 *  net.minecraft.world.entity.decoration.BlockAttachedEntity
 *  net.minecraft.world.entity.decoration.Mannequin
 *  net.minecraft.world.entity.item.ItemEntity
 *  net.minecraft.world.entity.player.Player
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
 */
package ultrafps.mixin;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ultrafps.UltraFps;

@Mixin(value={EntityRenderDispatcher.class})
public abstract class EntityRenderDispatcherMixin {
    @Inject(method={"shouldRender"}, at={@At(value="HEAD")}, cancellable=true)
    private void ultrafps$cullClutter(Entity entity, Frustum frustum, double d, double d2, double d3, float f, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        double d4;
        if (entity instanceof ItemEntity || entity instanceof ExperienceOrb) {
            d4 = UltraFps.droppedItemDistSq;
        } else if (entity instanceof BlockAttachedEntity || entity instanceof ArmorStand || entity instanceof Mannequin) {
            d4 = UltraFps.decorationDistSq;
        } else if (entity instanceof Display.TextDisplay) {
            d4 = UltraFps.textDisplayDistSq;
        } else if (entity instanceof Display) {
            d4 = UltraFps.displayDistSq;
        } else if (entity instanceof LivingEntity && !(entity instanceof Player) && entity.getBbWidth() <= 3.0f) {
            d4 = UltraFps.mobDistSq;
        } else {
            return;
        }
        double d5 = entity.getX() - d;
        double d6 = entity.getY() - d2;
        double d7 = entity.getZ() - d3;
        if (d5 * d5 + d6 * d6 + d7 * d7 > d4) {
            callbackInfoReturnable.setReturnValue(false);
        }
    }
}

