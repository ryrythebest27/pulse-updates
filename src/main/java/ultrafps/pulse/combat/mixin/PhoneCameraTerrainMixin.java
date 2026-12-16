package ultrafps.pulse.combat.mixin;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.phone.AvatarCamera;
import ultrafps.pulse.phone.call.CameraTerrainAudit;
@Mixin(LevelRenderer.class)
public abstract class PhoneCameraTerrainMixin {
    @Inject(method="invalidateCompiledGeometry",at=@At("HEAD"))
    private void pulse$countGeometry(CallbackInfo ci){if(AvatarCamera.rendering)CameraTerrainAudit.auxiliaryGeometry++;else CameraTerrainAudit.primaryGeometry++;}
    @Inject(method="resetLevelRenderData",at=@At("HEAD"))
    private void pulse$countResets(CallbackInfo ci){if(AvatarCamera.rendering||AvatarCamera.isAuxiliary(this))CameraTerrainAudit.auxiliaryResets++;else CameraTerrainAudit.primaryResets++;}
}
