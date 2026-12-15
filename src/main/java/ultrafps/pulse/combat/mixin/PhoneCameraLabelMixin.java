package ultrafps.pulse.combat.mixin;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import ultrafps.pulse.phone.PhoneHook;
@Pseudo @Mixin(targets="fr.zeffut.mcphone.client.ui.CallScreen",remap=false)
public abstract class PhoneCameraLabelMixin {
    @ModifyExpressionValue(method="render",at=@At(value="INVOKE",target="Lfr/zeffut/mcphone/client/Selfie;active()Z"))
    private static boolean pulse$frontLabel(boolean original){return PhoneHook.inCall()?PhoneHook.instance.avatar.v:original;}
}
