package ultrafps.pulse.combat.mixin;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.phone.AvatarCamera;
@Mixin(GameRenderer.class)
public abstract class PhoneCameraSceneMixin {
    @ModifyExpressionValue(method="<init>",at=@At(value="INVOKE",target="Ljava/lang/Runtime;availableProcessors()I"))
    private int pulse$smallScenePool(int cores){return AvatarCamera.rendering?Math.min(2,cores):cores;}
    @Inject(method="close",at=@At("HEAD"))
    private void pulse$disposeIndependentCamera(CallbackInfo ci){if(!AvatarCamera.rendering&&!AvatarCamera.isAuxiliary(this))AvatarCamera.close();}
    @Inject(method="onResourceManagerReload",at=@At("HEAD"))
    private void pulse$reloadIndependentCamera(CallbackInfo ci){if(!AvatarCamera.isAuxiliary(this))AvatarCamera.invalidate();}
}
