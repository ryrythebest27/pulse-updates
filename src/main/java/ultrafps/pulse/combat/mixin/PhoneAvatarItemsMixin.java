package ultrafps.pulse.combat.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ultrafps.pulse.phone.AvatarCamera;
@Pseudo @Mixin(targets="fr.zeffut.mcphone.client.net.Presence",remap=false)
public abstract class PhoneAvatarItemsMixin {
    @Inject(method="amount",at=@At("RETURN"),cancellable=true)
    private static void pulse$showActualEquipment(CallbackInfoReturnable<Float> ci){if(AvatarCamera.rendering)ci.setReturnValue(0f);}
}
