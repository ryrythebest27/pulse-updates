package ultrafps.pulse.combat.mixin;

import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ultrafps.pulse.Setting;
import ultrafps.pulse.combat.MenuInputCapture;
import ultrafps.pulse.screen.PulseMenuScreen;

@Mixin(value=PulseMenuScreen.class, remap=false)
public abstract class BlockSearchMenuMixin implements MenuInputCapture {
    @Shadow private Setting.Text editing;
    @Shadow private String editBuffer;
    @Shadow private boolean searchFocus;
    @Shadow private Setting.Key capturing;
    @Override public boolean pulse$capturesMovementInput() { return searchFocus || editing != null || capturing != null; }
    @Inject(method="type",at=@At("RETURN"))
    private void pulse$searchType(String text,CallbackInfo ci) { updateSearch(); }
    @Inject(method="keyPressed",at=@At("RETURN"))
    private void pulse$searchKey(KeyEvent key,CallbackInfoReturnable<Boolean> ci) { updateSearch(); }
    private void updateSearch() { if(editing!=null && editing.id.equals("blockSearch")) editing.v=editBuffer; }
    @ModifyConstant(method="listingRows",constant=@Constant(stringValue="Show / hide this waypoint"))
    private String pulse$toggleLabel(String value) { return "Enable / disable"; }
}
