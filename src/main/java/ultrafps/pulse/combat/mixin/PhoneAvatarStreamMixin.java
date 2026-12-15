package ultrafps.pulse.combat.mixin;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.phone.AvatarCamera;
@Pseudo @Mixin(targets="fr.zeffut.mcphone.client.FrameGrabber",remap=false)
public abstract class PhoneAvatarStreamMixin {
    @Inject(method="wantStream",at=@At("HEAD"),cancellable=true)
    private static void pulse$avatarStream(int height,Consumer<BufferedImage> consumer,CallbackInfo ci){if(AvatarCamera.request(height,consumer))ci.cancel();}
}
