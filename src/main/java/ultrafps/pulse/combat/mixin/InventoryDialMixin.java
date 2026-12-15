package ultrafps.pulse.combat.mixin;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ultrafps.pulse.combat.BackSlapDial;
import ultrafps.pulse.combat.InventoryDialAccess;

@Mixin(AbstractContainerScreen.class)
public abstract class InventoryDialMixin implements InventoryDialAccess {
    @Shadow protected int leftPos;
    @Shadow protected int topPos;
    @Shadow @Final protected int imageWidth;
    @Shadow @Final protected int imageHeight;
    @Unique private BackSlapDial pulseCombat$dial;

    @Override public BackSlapDial pulseCombat$getDial() {
        if (!((Object) this instanceof InventoryScreen) && !((Object) this instanceof CreativeModeInventoryScreen)) return null;
        if (pulseCombat$dial == null) pulseCombat$dial = new BackSlapDial();
        Screen screen = (Screen) (Object) this;
        pulseCombat$dial.layout(screen.width, screen.height, leftPos, topPos, imageWidth, imageHeight);
        return pulseCombat$dial;
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void pulseCombat$click(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> ci) {
        BackSlapDial dial = pulseCombat$getDial();
        if (dial != null && dial.click(event.x(), event.y(), event.button())) ci.setReturnValue(true);
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
    private void pulseCombat$drag(MouseButtonEvent event, double dx, double dy, CallbackInfoReturnable<Boolean> ci) {
        BackSlapDial dial = pulseCombat$getDial();
        if (dial != null && dial.drag(event.x(), event.y())) ci.setReturnValue(true);
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void pulseCombat$release(MouseButtonEvent event, CallbackInfoReturnable<Boolean> ci) {
        BackSlapDial dial = pulseCombat$getDial();
        if (dial != null && dial.release(event.x(), event.y())) ci.setReturnValue(true);
    }
}
