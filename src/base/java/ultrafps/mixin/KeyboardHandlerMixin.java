/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.KeyboardHandler
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.screens.Screen
 *  net.minecraft.client.input.KeyEvent
 *  org.spongepowered.asm.mixin.Final
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.Shadow
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package ultrafps.mixin;

import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.UltraFpsConfig;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.screen.HudEditorScreen;

@Mixin(value={KeyboardHandler.class})
public abstract class KeyboardHandlerMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method={"keyPress"}, at={@At(value="HEAD")}, cancellable=true)
    private void ultrafps$openPanel(long l, int n, KeyEvent keyEvent, CallbackInfo callbackInfo) {
        if (n == 1 && keyEvent.key() == UltraFpsConfig.menuKey && this.minecraft.gui.screen() == null) {
            this.minecraft.gui.setScreen((Screen)new HudEditorScreen());
            callbackInfo.cancel();
            return;
        }
        try {
            Pulse.onKey(this.minecraft, keyEvent.key(), n);
        }
        catch (Throwable throwable) {
            Pulse.LOG.warn("Pulse key handling failed", throwable);
        }
    }
}

