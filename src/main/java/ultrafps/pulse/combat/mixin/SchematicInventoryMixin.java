package ultrafps.pulse.combat.mixin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.combat.Schematics;

@Mixin(AbstractContainerScreen.class)
public abstract class SchematicInventoryMixin {
    @Inject(method="extractSlot",at=@At("RETURN"))
    private void pulse$neededMaterial(GuiGraphicsExtractor graphics,Slot slot,int mouseX,int mouseY,CallbackInfo ci){
        var module=Schematics.instance;var player=Minecraft.getInstance().player;
        if(module==null||player==null||slot.container!=player.getInventory()||!module.highlightItem(slot.getItem()))return;
        int x=slot.x,y=slot.y,color=0xff70ed86;
        graphics.fill(x-1,y-1,x+17,y,color);graphics.fill(x-1,y+16,x+17,y+17,color);
        graphics.fill(x-1,y,x,y+16,color);graphics.fill(x+16,y,x+17,y+16,color);
        graphics.fill(x+2,y+14,x+14,y+16,0xbb70ed86);
    }
}
