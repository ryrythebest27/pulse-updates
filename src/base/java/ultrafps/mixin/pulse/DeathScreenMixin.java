/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.GuiGraphicsExtractor
 *  net.minecraft.client.gui.screens.DeathScreen
 *  net.minecraft.client.player.LocalPlayer
 *  net.minecraft.network.chat.Component
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package ultrafps.mixin.pulse;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.mods.SurvivalMods;

@Mixin(value={DeathScreen.class})
public abstract class DeathScreenMixin {
    @Inject(method={"<init>"}, at={@At(value="RETURN")})
    private void pulse$died(Component component, boolean bl, LocalPlayer localPlayer, CallbackInfo callbackInfo) {
        try {
            SurvivalMods.onDeath(Minecraft.getInstance());
        }
        catch (Throwable throwable) {
            Pulse.LOG.warn("Pulse death hook failed", throwable);
        }
    }

    @Inject(method={"extractRenderState"}, at={@At(value="TAIL")})
    private void pulse$coords(GuiGraphicsExtractor guiGraphicsExtractor, int n, int n2, float f, CallbackInfo callbackInfo) {
        String string = SurvivalMods.deathScreenText();
        if (string == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        int n3 = guiGraphicsExtractor.guiWidth();
        guiGraphicsExtractor.centeredText(minecraft.font, string, n3 / 2, 112, -30086);
    }
}

