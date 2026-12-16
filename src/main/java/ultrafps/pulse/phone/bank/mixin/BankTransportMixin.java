package ultrafps.pulse.phone.bank.mixin;
import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;import ultrafps.pulse.phone.bank.PulseBank;
/** Guard only the removed upstream pay/daily operations; calls, mic and contact traffic pass through. */
@Pseudo @Mixin(targets="fr.zeffut.mcphone.client.net.PhoneNet",remap=false)
public abstract class BankTransportMixin {
    @Unique private static boolean pulse$bankReadOnly(){return true;}
    @Inject(method="send(Ljava/lang/Object;)Z",at=@At("HEAD"),cancellable=true)private static void pulse$readOnlyUpstream(Object message,CallbackInfoReturnable<Boolean> cir){if(PulseBank.upstreamPayment(message))cir.setReturnValue(false);}
}
