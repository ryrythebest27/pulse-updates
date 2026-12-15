package ultrafps.pulse.combat.mixin;
import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ultrafps.pulse.phone.AvatarCamera;
@Mixin(Window.class)
public abstract class PhoneCameraWindowMixin {
    @Inject(method="getWidth",at=@At("HEAD"),cancellable=true)
    private void pulse$cameraWidth(CallbackInfoReturnable<Integer> ci){if(AvatarCamera.rendering)ci.setReturnValue(AvatarCamera.pixelsWidth);}
    @Inject(method="getHeight",at=@At("HEAD"),cancellable=true)
    private void pulse$cameraHeight(CallbackInfoReturnable<Integer> ci){if(AvatarCamera.rendering)ci.setReturnValue(AvatarCamera.pixelsHeight);}
}
