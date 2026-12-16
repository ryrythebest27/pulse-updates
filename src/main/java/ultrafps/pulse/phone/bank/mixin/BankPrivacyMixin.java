package ultrafps.pulse.phone.bank.mixin;
import java.awt.*;import fr.zeffut.mcphone.client.ui.Ctx;import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;import ultrafps.pulse.phone.bank.PulseBank;
@Pseudo @Mixin(targets="fr.zeffut.mcphone.client.apps.SettingsApp",remap=false)
public abstract class BankPrivacyMixin {
    @Shadow private double rowY;
    @Inject(method="choiceRow",at=@At("HEAD"),cancellable=true)private void pulse$giftPrivacy(Graphics2D g,Ctx c,String glyph,Color color,@Coerce Object choice,boolean last,CallbackInfo ci){if("money".equals(glyph)){PulseBank.privacyRow(g,c,rowY);rowY+=44;ci.cancel();}}
}
