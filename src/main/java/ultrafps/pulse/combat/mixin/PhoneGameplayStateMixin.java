package ultrafps.pulse.combat.mixin;
import fr.zeffut.mcphone.client.PhoneState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.phone.PhoneHook;
@Pseudo @Mixin(targets="fr.zeffut.mcphone.client.PhoneState",remap=false)
public abstract class PhoneGameplayStateMixin {
    @Inject(method="setOpen",at=@At("HEAD"),cancellable=true)
    private static void pulse$phoneCard(boolean value,CallbackInfo ci){if(value&&PhoneHook.instance!=null&&!PhoneHook.instance.active())ci.cancel();}
    @Inject(method="isOpen",at=@At("RETURN"),cancellable=true)
    private static void pulse$freeOtherHand(CallbackInfoReturnable<Boolean> ci){if(PhoneHook.worldInput>0&&!PhoneState.isFocused())ci.setReturnValue(false);}
    @Inject(method="handsDown",at=@At("RETURN"),cancellable=true)
    private static void pulse$keepWeapon(CallbackInfoReturnable<Float> ci){if(!PhoneState.isFocused())ci.setReturnValue(0f);}
    @Inject(method="hidesHud",at=@At("RETURN"),cancellable=true)
    private static void pulse$keepHotbar(CallbackInfoReturnable<Boolean> ci){if(!PhoneState.isFocused())ci.setReturnValue(false);}
}
