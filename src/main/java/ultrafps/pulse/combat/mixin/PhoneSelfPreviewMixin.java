package ultrafps.pulse.combat.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ultrafps.pulse.phone.PhoneHook;
@Pseudo @Mixin(targets="fr.zeffut.mcphone.client.ui.PhoneOS",remap=false)
public abstract class PhoneSelfPreviewMixin {
    @Inject(method="live(Ljava/awt/Graphics2D;DDDDD)Z",at=@At("HEAD"),cancellable=true)
    private void pulse$avatarSelfPreview(CallbackInfoReturnable<Boolean> ci){if(PhoneHook.inCall()&&PhoneHook.instance.avatar.v)ci.setReturnValue(false);}
}
