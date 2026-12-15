package ultrafps.pulse.combat.mixin;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import ultrafps.pulse.phone.AvatarCamera;
@Mixin(Camera.class)
public abstract class PhoneCameraDistanceMixin {
    @ModifyArg(method="alignWithEntity",at=@At(value="INVOKE",target="Lnet/minecraft/client/Camera;getMaxZoom(F)F"),index=0)
    private float pulse$armLength(float distance){return AvatarCamera.rendering?Math.min(distance,2.1f):distance;}
}
