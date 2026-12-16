package ultrafps.pulse.phone.bank.mixin;
import fr.zeffut.mcphone.client.ui.App;import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Pseudo @Mixin(targets="fr.zeffut.mcphone.client.ui.App",remap=false)
public abstract class BankLabelMixin {
    @Inject(method="label",at=@At("HEAD"),cancellable=true)private void pulse$label(CallbackInfoReturnable<String> cir){String id=((App)(Object)this).id;if("bank".equals(id)||"pulse_wallet".equals(id))cir.setReturnValue("Pulse Bank");}
}
