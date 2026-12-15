/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.gui.GuiGraphicsExtractor
 *  net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent
 *  net.minecraft.world.inventory.tooltip.TooltipComponent
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Redirect
 */
package ultrafps.mixin.pulse;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value={GuiGraphicsExtractor.class})
public abstract class GuiGraphicsTooltipMixin {
    @Redirect(method={"lambda$setTooltipForNextFrame$0", "lambda$setTooltipForNextFrame$1"}, at={@At(value="INVOKE", target="Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipComponent;create(Lnet/minecraft/world/inventory/tooltip/TooltipComponent;)Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipComponent;")}, require=0)
    private static ClientTooltipComponent pulse$ownTooltip(TooltipComponent tooltipComponent) {
        if (tooltipComponent instanceof ClientTooltipComponent) {
            ClientTooltipComponent clientTooltipComponent = (ClientTooltipComponent)tooltipComponent;
            return clientTooltipComponent;
        }
        return ClientTooltipComponent.create((TooltipComponent)tooltipComponent);
    }
}

