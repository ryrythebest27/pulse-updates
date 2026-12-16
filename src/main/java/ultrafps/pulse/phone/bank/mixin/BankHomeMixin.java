package ultrafps.pulse.phone.bank.mixin;
import java.awt.Graphics2D;import java.util.List;import fr.zeffut.mcphone.client.ui.*;import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;import ultrafps.pulse.phone.bank.PulseBank;
@Pseudo @Mixin(targets="fr.zeffut.mcphone.client.ui.PhoneOS",remap=false)
public abstract class BankHomeMixin {
    @Shadow @Final private List<App> apps;
    @ModifyVariable(method="open(Ljava/lang/String;Ljava/awt/geom/Rectangle2D;)V",at=@At("HEAD"),argsOnly=true,ordinal=0)private String pulse$bankRoute(String id){return "bank".equals(id)?"pulse_wallet":id;}
    @Inject(method="register",at=@At("TAIL"))private void pulse$oneBank(App app,CallbackInfo ci){if("pulse_wallet".equals(app.id))apps.remove(app);}
    @Inject(method="renderWidgets",at=@At("TAIL"))private void pulse$balance(Graphics2D g,Ctx c,boolean dark,CallbackInfo ci){PulseBank.widget(g,c);}
    @Inject(method="notify(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/Runnable;)V",at=@At("HEAD"),cancellable=true)private void pulse$hideLegacyMoneyNotice(String app,String title,String body,Runnable onTap,CallbackInfo ci){if("bank".equals(app))ci.cancel();}
}
