package ultrafps.pulse.combat.mixin;
import java.awt.Graphics2D;
import fr.zeffut.mcphone.client.ui.Ctx;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Pseudo @Mixin(targets="fr.zeffut.mcphone.client.ui.CallScreen",remap=false)
public abstract class PhoneCallScreenMixin {
    @Inject(method="render",at=@At("HEAD"),cancellable=true)
    private static void pulse$clearCallLayout(Graphics2D graphics,Ctx context,CallbackInfo ci){if(ultrafps.pulse.phone.call.PhoneCallView.render(graphics,context))ci.cancel();}
}
