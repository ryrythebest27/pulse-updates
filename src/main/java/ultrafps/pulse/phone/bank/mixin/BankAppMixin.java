package ultrafps.pulse.phone.bank.mixin;
import java.awt.Graphics2D;import fr.zeffut.mcphone.client.ui.Ctx;import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.*;import ultrafps.pulse.phone.bank.PulseBank;
/** Keep the typed upstream BankApp object for Contacts, while replacing every active UI/action. */
@Pseudo @Mixin(targets="fr.zeffut.mcphone.client.apps.BankApp",remap=false)
public abstract class BankAppMixin {
    @Inject(method="payTo",at=@At("HEAD"),cancellable=true)private void pulse$contact(String number,CallbackInfo ci){PulseBank.payTo(number);ci.cancel();}
    @Inject(method="onOpen",at=@At("HEAD"),cancellable=true)private void pulse$open(CallbackInfo ci){PulseBank.app().onOpen();ci.cancel();}
    @Inject(method="tick",at=@At("HEAD"),cancellable=true)private void pulse$tick(CallbackInfo ci){ci.cancel();}
    @Inject(method="pay",at=@At("HEAD"),cancellable=true)private void pulse$noPublicPayment(CallbackInfo ci){ci.cancel();}
    @Inject(method="render",at=@At("HEAD"),cancellable=true)private void pulse$render(Graphics2D g,Ctx c,CallbackInfo ci){PulseBank.app().render(g,c);ci.cancel();}
    @Inject(method="back",at=@At("HEAD"),cancellable=true)private void pulse$back(CallbackInfoReturnable<Boolean> cir){cir.setReturnValue(PulseBank.app().back());}
}
