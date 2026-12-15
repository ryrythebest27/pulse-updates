/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.MouseHandler
 *  net.minecraft.client.input.MouseButtonInfo
 *  net.minecraft.client.player.LocalPlayer
 *  org.spongepowered.asm.mixin.Final
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.Shadow
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.Redirect
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package ultrafps.mixin.pulse;

import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.mods.CameraMods;

@Mixin(value={MouseHandler.class})
public abstract class MouseHandlerMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method={"onButton"}, at={@At(value="HEAD")})
    private void pulse$click(long l, MouseButtonInfo mouseButtonInfo, int n, CallbackInfo callbackInfo) {
        Pulse.onMouseButton(this.minecraft, mouseButtonInfo.button(), n);
    }

    @Inject(method={"onScroll"}, at={@At(value="HEAD")}, cancellable=true)
    private void pulse$zoomScroll(long l, double d, double d2, CallbackInfo callbackInfo) {
        if (this.minecraft.gui.screen() == null && this.minecraft.player != null && CameraMods.scroll(d2)) {
            callbackInfo.cancel();
        }
    }

    @Redirect(method={"turnPlayer"}, at={@At(value="INVOKE", target="Lnet/minecraft/client/player/LocalPlayer;turn(DD)V")})
    private void pulse$turn(LocalPlayer localPlayer, double d, double d2) {
        double d3 = CameraMods.sensitivity();
        if (!CameraMods.turn(localPlayer, d * d3, d2 * d3)) {
            localPlayer.turn(d * d3, d2 * d3);
        }
    }
}

