/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.world.inventory.tooltip.TooltipComponent
 *  net.minecraft.world.item.ItemStack
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
 */
package ultrafps.mixin;

import java.util.Optional;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ultrafps.UltraFpsConfig;
import ultrafps.pulse.mods.ShulkerTooltip;

@Mixin(value={ItemStack.class})
public abstract class ItemStackMixin {
    @Inject(method={"getTooltipImage"}, at={@At(value="RETURN")}, cancellable=true)
    private void pulse$shulkerPreview(CallbackInfoReturnable<Optional<TooltipComponent>> callbackInfoReturnable) {
        ShulkerTooltip shulkerTooltip = ShulkerTooltip.of((ItemStack)(Object)this);
        if (shulkerTooltip != null) {
            callbackInfoReturnable.setReturnValue(Optional.of(shulkerTooltip));
        }
    }

    @Inject(method={"hasFoil"}, at={@At(value="HEAD")}, cancellable=true)
    private void ultrafps$noGlint(CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        if (UltraFpsConfig.hideGlint) {
            callbackInfoReturnable.setReturnValue(false);
        }
    }
}

