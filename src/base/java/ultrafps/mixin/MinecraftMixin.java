/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.Unique
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
 */
package ultrafps.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ultrafps.ProfileRecorder;
import ultrafps.UltraFps;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.mods.CameraMods;

@Mixin(value={Minecraft.class})
public abstract class MinecraftMixin {
    @Unique
    private boolean ultrafps$profileChecked;

    @Inject(method={"tick"}, at={@At(value="HEAD")})
    private void ultrafps$applyProfile(CallbackInfo callbackInfo) {
        if (!this.ultrafps$profileChecked) {
            this.ultrafps$profileChecked = true;
            UltraFps.onFirstTick((Minecraft)(Object)this);
            Pulse.init();
        }
        ProfileRecorder.tick((Minecraft)(Object)this);
        Pulse.tick((Minecraft)(Object)this);
    }

    @Inject(method={"startAttack"}, at={@At(value="HEAD")}, cancellable=true)
    private void pulse$noAttack(CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        if (CameraMods.blockInteraction()) {
            callbackInfoReturnable.setReturnValue(false);
        }
    }

    @Inject(method={"startUseItem"}, at={@At(value="HEAD")}, cancellable=true)
    private void pulse$noUse(CallbackInfo callbackInfo) {
        if (CameraMods.blockInteraction()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method={"stop"}, at={@At(value="HEAD")}, require=0)
    private void pulse$saveOnQuit(CallbackInfo callbackInfo) {
        Pulse.save();
    }
}

