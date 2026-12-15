package ultrafps.pulse.combat.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.combat.BackSlapDial;
import ultrafps.pulse.combat.InventoryDialAccess;

// InventoryScreen's recipe-book parent bypasses AbstractContainerScreen.extractRenderState.
// Hook both concrete screens so the widget is drawn after the entire inventory.
@Mixin({InventoryScreen.class, CreativeModeInventoryScreen.class})
public abstract class InventoryDialRenderMixin {
    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void pulseCombat$draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        BackSlapDial dial = ((InventoryDialAccess) this).pulseCombat$getDial();
        if (dial != null) dial.render(graphics);
    }
}
