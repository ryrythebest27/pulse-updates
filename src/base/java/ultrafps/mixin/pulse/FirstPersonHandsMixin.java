/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.vertex.PoseStack
 *  net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer
 *  net.minecraft.client.renderer.SubmitNodeCollector
 *  net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState
 *  net.minecraft.client.renderer.state.level.PlayerRenderState
 *  net.minecraft.world.InteractionHand
 *  net.minecraft.world.entity.HumanoidArm
 *  net.minecraft.world.item.ItemStack
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.Unique
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package ultrafps.mixin.pulse;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.mods.CameraMods;
import ultrafps.pulse.mods.PvpMods;

@Mixin(value={FirstPersonHandsAndItemsRenderer.class})
public abstract class FirstPersonHandsMixin {
    @Unique
    private ItemStack pulse$stack = ItemStack.EMPTY;
    @Unique
    private boolean pulse$main;

    @Inject(method={"submitHandsWithItems"}, at={@At(value="HEAD")}, cancellable=true)
    private void pulse$hideHand(float f, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, PlayerRenderState playerRenderState, FirstPersonHandsAndItemsRenderState firstPersonHandsAndItemsRenderState, CallbackInfo callbackInfo) {
        if (CameraMods.hideHand()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method={"submitArmWithItem"}, at={@At(value="HEAD")})
    private void pulse$remember(PlayerRenderState playerRenderState, FirstPersonHandsAndItemsRenderState firstPersonHandsAndItemsRenderState, float f, float f2, InteractionHand interactionHand, float f3, ItemStack itemStack, float f4, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int n, CallbackInfo callbackInfo) {
        this.pulse$stack = itemStack;
        this.pulse$main = interactionHand == InteractionHand.MAIN_HAND;
    }

    @Inject(method={"applyItemArmTransform"}, at={@At(value="TAIL")})
    private void pulse$transform(PoseStack poseStack, HumanoidArm humanoidArm, float f, CallbackInfo callbackInfo) {
        try {
            PvpMods.heldItemTransform(poseStack, this.pulse$stack, this.pulse$main, humanoidArm == HumanoidArm.RIGHT);
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }
}

