package ultrafps.pulse.combat.mixin;
import net.minecraft.client.multiplayer.ClientChunkCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.phone.AvatarCamera;
import ultrafps.pulse.phone.call.CameraTerrainAudit;
@Mixin(ClientChunkCache.class)
public abstract class PhoneCameraChunkMixin {
    @Inject(method="flipUpdateTrackingSets",at=@At("HEAD"),cancellable=true)
    private void pulse$keepPrimaryUpdates(CallbackInfo ci){if(AvatarCamera.rendering){CameraTerrainAudit.blockedAuxiliaryFlips++;ci.cancel();}else{CameraTerrainAudit.primaryFlips++;AvatarCamera.copyChunkUpdates((ClientChunkCache)(Object)this);}}
}
