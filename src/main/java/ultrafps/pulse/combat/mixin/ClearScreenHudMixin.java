package ultrafps.pulse.combat.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.combat.ClearScreen;

@Mixin(Hud.class)
public class ClearScreenHudMixin {
    @Inject(method = "extractConfusionOverlay", at = @At("HEAD"), cancellable = true)
    private void pulse$nausea(GuiGraphicsExtractor graphics, float strength, CallbackInfo ci) {
        if (ClearScreen.nauseaBlocked()) ci.cancel();
    }
    @Inject(method = "extractTextureOverlay", at = @At("HEAD"), cancellable = true)
    private void pulse$pumpkin(GuiGraphicsExtractor graphics, Identifier texture, float alpha, CallbackInfo ci) {
        if (ClearScreen.pumpkinBlocked() && texture.equals(Identifier.withDefaultNamespace("textures/misc/pumpkinblur.png"))) ci.cancel();
    }
}
