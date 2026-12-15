package ultrafps.pulse.combat.mixin;
import java.awt.image.BufferedImage;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ultrafps.pulse.phone.apps.PhoneAppIcons;
@Pseudo @Mixin(targets="fr.zeffut.mcphone.client.ui.Ui",remap=false)
public abstract class PhoneAppIconsMixin {
    @Inject(method="icon",at=@At("HEAD"),cancellable=true)
    private static void pulse$icon(String id,CallbackInfoReturnable<BufferedImage> ci){BufferedImage image=PhoneAppIcons.icon(id);if(image!=null)ci.setReturnValue(image);}
}
