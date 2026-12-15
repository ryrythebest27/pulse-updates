package ultrafps.pulse.combat.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.phone.PhoneHook;
@Pseudo @Mixin(targets="fr.zeffut.mcphone.client.net.Calls",remap=false)
public abstract class PhoneCallStateMixin {
    @Inject(method="afterChange",at=@At("HEAD"))
    private void pulse$isolateVoice(CallbackInfo ci){PhoneHook.syncCall();}
}
