package ultrafps.pulse.combat.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.phone.PhoneHook;
@Pseudo @Mixin(targets="fr.zeffut.mcphone.client.Selfie",remap=false)
public abstract class PhoneCameraFlipMixin {
    @Inject(method="startCall",at=@At("HEAD"),cancellable=true)
    private static void pulse$flipIndependentCamera(CallbackInfo ci){if(PhoneHook.inCall()){PhoneHook.instance.avatar.v=!PhoneHook.instance.avatar.v;ultrafps.pulse.Pulse.markDirty();ci.cancel();}}
}
