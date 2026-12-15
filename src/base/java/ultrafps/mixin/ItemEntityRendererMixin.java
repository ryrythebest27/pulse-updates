/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.vertex.PoseStack
 *  com.mojang.math.Axis
 *  net.minecraft.client.renderer.SubmitNodeCollector
 *  net.minecraft.client.renderer.entity.ItemEntityRenderer
 *  net.minecraft.client.renderer.entity.state.ItemEntityRenderState
 *  net.minecraft.client.renderer.state.level.CameraRenderState
 *  net.minecraft.world.entity.item.ItemEntity
 *  net.minecraft.world.phys.AABB
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.Redirect
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package ultrafps.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.UltraFpsConfig;
import ultrafps.duck.ItemLanding;
import ultrafps.duck.ItemPose;
import ultrafps.pulse.mods.PvpMods;

@Mixin(value={ItemEntityRenderer.class})
public abstract class ItemEntityRendererMixin {
    private static final String SUBMIT = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V";
    private static final float SETTLE_TICKS = 4.0f;
    private static final float FLAT_SPIN = 2.5f;

    @Inject(method={"extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V"}, at={@At(value="TAIL")})
    private void ultrafps$trackLanding(ItemEntity itemEntity, ItemEntityRenderState itemEntityRenderState, float f, CallbackInfo callbackInfo) {
        ItemLanding itemLanding = (ItemLanding)itemEntity;
        ItemPose itemPose = (ItemPose)itemEntityRenderState;
        itemPose.ultrafps$setScale(PvpMods.droppedItemScale(itemEntity.getItem()));
        float f2 = ItemEntity.getSpin((float)itemEntityRenderState.ageInTicks, (float)itemEntityRenderState.bobOffset);
        if (!itemEntityRenderState.item.usesBlockLight()) {
            f2 *= 2.5f;
        }
        if (itemEntity.onGround()) {
            if (itemLanding.ultrafps$landAge() < 0.0f) {
                itemLanding.ultrafps$setLandAge(itemEntityRenderState.ageInTicks);
                itemLanding.ultrafps$setRestAngle(f2);
            }
            float f3 = (itemEntityRenderState.ageInTicks - itemLanding.ultrafps$landAge()) / 4.0f;
            f3 = Math.max(0.0f, Math.min(1.0f, f3));
            itemPose.ultrafps$setAngle(itemLanding.ultrafps$restAngle());
            itemPose.ultrafps$setSettle(f3 * f3 * (3.0f - 2.0f * f3));
        } else {
            itemLanding.ultrafps$setLandAge(-1.0f);
            itemPose.ultrafps$setAngle(f2);
            itemPose.ultrafps$setSettle(0.0f);
        }
    }

    @Redirect(method={"submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V"}, at={@At(value="INVOKE", target="Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V", ordinal=0)})
    private void ultrafps$restOnGround(PoseStack poseStack, float f, float f2, float f3, ItemEntityRenderState itemEntityRenderState, PoseStack poseStack2, SubmitNodeCollector submitNodeCollector, CameraRenderState cameraRenderState) {
        if (!UltraFpsConfig.flatItems) {
            poseStack.translate(f, f2, f3);
            return;
        }
        AABB aABB = itemEntityRenderState.item.getModelBoundingBox();
        if (!itemEntityRenderState.item.usesBlockLight()) {
            poseStack.translate(f, (float)aABB.maxZ + 0.005f, f3);
            return;
        }
        float f4 = ((ItemPose)itemEntityRenderState).ultrafps$settle();
        if (f4 <= 0.0f) {
            poseStack.translate(f, f2, f3);
            return;
        }
        float f5 = (float)(-aABB.minY);
        poseStack.translate(f, f2 + (f5 - f2) * f4, f3);
    }

    @Redirect(method={"submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V"}, at={@At(value="INVOKE", target="Lcom/mojang/blaze3d/vertex/PoseStack;rotate(Lcom/mojang/math/Axis;F)V", ordinal=0)})
    private void ultrafps$spinThenRest(PoseStack poseStack, Axis axis, float f, ItemEntityRenderState itemEntityRenderState, PoseStack poseStack2, SubmitNodeCollector submitNodeCollector, CameraRenderState cameraRenderState) {
        float f2 = ((ItemPose)itemEntityRenderState).ultrafps$scale();
        if (f2 != 1.0f) {
            poseStack.scale(f2, f2, f2);
        }
        if (!UltraFpsConfig.flatItems) {
            poseStack.rotate(axis, f);
            return;
        }
        poseStack.rotate(Axis.YP, ((ItemPose)itemEntityRenderState).ultrafps$angle());
        if (!itemEntityRenderState.item.usesBlockLight()) {
            poseStack.rotate(Axis.XP, 1.5707964f);
        }
    }
}

