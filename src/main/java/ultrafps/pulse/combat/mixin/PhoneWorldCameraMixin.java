package ultrafps.pulse.combat.mixin;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.phone.AvatarCamera;
@Mixin(GameRenderer.class)
public abstract class PhoneWorldCameraMixin {
    @Inject(method="extract",at=@At("HEAD"))
    private void pulse$frontCamera(DeltaTracker delta,boolean advance,CallbackInfo ci){if(!AvatarCamera.isAuxiliary(this))ultrafps.pulse.phone.call.CameraTerrainAudit.primaryExtracts++;AvatarCamera.capture((GameRenderer)(Object)this,delta,advance);}
    @Inject(method={"render3dHud","tryTakeScreenshotIfNeeded"},at=@At("HEAD"),cancellable=true)
    private void pulse$noAuxiliaryHud(CallbackInfo ci){if(AvatarCamera.rendering)ci.cancel();}
}
