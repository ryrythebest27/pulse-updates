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
    @ModifyConstant(method="onWorldRendered",constant=@Constant(longValue=120L))
    private static long pulse$boundedRearStream(long original){if(!ultrafps.pulse.phone.PhoneHook.inCall())return original;var calls=fr.zeffut.mcphone.client.net.Calls.get();return ultrafps.pulse.phone.call.CallVideoPolicy.interval(calls.direct(),calls.current().group(),0);}
}
