package ultrafps.pulse.combat.mixin;
import net.minecraft.client.Options;
import net.minecraft.client.CameraType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ultrafps.pulse.phone.AvatarCamera;
import ultrafps.pulse.phone.call.CallVideoPolicy;
@Mixin(Options.class)
public abstract class PhoneCameraOptionsMixin {
    @Inject(method="getCameraType",at=@At("HEAD"),cancellable=true)
    private void pulse$frontSceneOnly(CallbackInfoReturnable<CameraType> ci){if(AvatarCamera.rendering)ci.setReturnValue(CameraType.THIRD_PERSON_FRONT);}
    @Inject(method="getEffectiveRenderDistance",at=@At("RETURN"),cancellable=true)
    private void pulse$boundedSceneOnly(CallbackInfoReturnable<Integer> ci){if(AvatarCamera.rendering)ci.setReturnValue(Math.min(CallVideoPolicy.TERRAIN_RADIUS,ci.getReturnValue()));}
}
