package ultrafps.pulse.combat.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Keeps the official adaptive encoder/backpressure/audio priority and only improves bounded tiers. */
@Pseudo @Mixin(targets="fr.zeffut.mcphone.client.net.Calls",remap=false)
public abstract class PhoneCallVideoMixin {
    @Shadow @Final @Mutable private static int[][] LEVELS;
    @Inject(method="<clinit>",at=@At("TAIL"))
    private static void pulse$balancedTiers(CallbackInfo ci){LEVELS=new int[][]{{640,66,26},{640,83,28},{560,100,30},{480,112,31},{432,125,32},{352,166,35},{288,200,37}};}
    @Inject(method="onLocalFrame",at=@At("HEAD"),cancellable=true)
    private void pulse$discardDisabledCamera(java.awt.image.BufferedImage image,CallbackInfo ci){var calls=fr.zeffut.mcphone.client.net.Calls.get();if(!calls.cameraOn()||calls.current()==null||!calls.current().connected())ci.cancel();}
    @ModifyArg(method="tick",at=@At(value="INVOKE",target="Lfr/zeffut/mcphone/client/FrameGrabber;wantStream(ILjava/util/function/Consumer;)V"),index=0)
    private int pulse$boundedLegacyResolution(int requested){var calls=fr.zeffut.mcphone.client.net.Calls.get();return calls.h264()?requested:calls.direct()?480:calls.current()!=null&&calls.current().group()?288:360;}
    @ModifyConstant(method="onLocalFrame",constant=@Constant(intValue=216))
    private int pulse$legacyGroupHeight(int original){return 288;}
    @ModifyConstant(method="onLocalFrame",constant=@Constant(intValue=288))
    private int pulse$legacyRelayHeight(int original){return 360;}
    @ModifyConstant(method="onLocalFrame",constant=@Constant(longValue=200L))
    private long pulse$legacyGroupInterval(long original){return 150;}
    @ModifyConstant(method="onLocalFrame",constant=@Constant(longValue=140L))
    private long pulse$legacyRelayInterval(long original){return 100;}
}
