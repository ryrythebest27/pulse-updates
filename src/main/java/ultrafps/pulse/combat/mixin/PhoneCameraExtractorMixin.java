package ultrafps.pulse.combat.mixin;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.multiplayer.ClientChunkCache;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.phone.AvatarCamera;
import ultrafps.pulse.phone.call.CameraTerrainAudit;
@Mixin(LevelExtractor.class)
public abstract class PhoneCameraExtractorMixin {
    @Redirect(method="extract",at=@At(value="INVOKE",target="Lnet/minecraft/client/multiplayer/ClientChunkCache;addedLoadedChunks()Lit/unimi/dsi/fastutil/longs/LongOpenHashSet;"))
    private LongOpenHashSet pulse$ownedAddedChunks(ClientChunkCache cache){return AvatarCamera.rendering?new LongOpenHashSet():cache.addedLoadedChunks();}
    @Redirect(method="extract",at=@At(value="INVOKE",target="Lnet/minecraft/client/multiplayer/ClientChunkCache;removedLoadedChunks()Lit/unimi/dsi/fastutil/longs/LongOpenHashSet;"))
    private LongOpenHashSet pulse$ownedRemovedChunks(ClientChunkCache cache){return AvatarCamera.rendering?new LongOpenHashSet():cache.removedLoadedChunks();}
    @Redirect(method="extract",at=@At(value="INVOKE",target="Lnet/minecraft/client/multiplayer/ClientChunkCache;addedEmptySections()Lit/unimi/dsi/fastutil/longs/LongOpenHashSet;"))
    private LongOpenHashSet pulse$ownedAddedEmpty(ClientChunkCache cache){return AvatarCamera.rendering?new LongOpenHashSet():cache.addedEmptySections();}
    @Redirect(method="extract",at=@At(value="INVOKE",target="Lnet/minecraft/client/multiplayer/ClientChunkCache;removedEmptySections()Lit/unimi/dsi/fastutil/longs/LongOpenHashSet;"))
    private LongOpenHashSet pulse$ownedRemovedEmpty(ClientChunkCache cache){return AvatarCamera.rendering?new LongOpenHashSet():cache.removedEmptySections();}
    @Inject(method="setSectionDirty(IIIZ)V",at=@At("HEAD"))
    private void pulse$mirrorWorldChanges(int x,int y,int z,boolean byPlayer,CallbackInfo ci){if(!AvatarCamera.isAuxiliary(this))AvatarCamera.forwardSectionDirty(x,y,z);}
    @Inject(method="blockChanged",at=@At("HEAD"))
    private void pulse$mirrorSodiumBlockChanges(BlockPos pos,int flags,CallbackInfo ci){if(!AvatarCamera.isAuxiliary(this))AvatarCamera.forwardDirtyArea(pos.getX()-1,pos.getY()-1,pos.getZ()-1,pos.getX()+1,pos.getY()+1,pos.getZ()+1);}
    @Inject(method="setBlocksDirty",at=@At("HEAD"))
    private void pulse$mirrorSodiumAreaChanges(int x0,int y0,int z0,int x1,int y1,int z1,CallbackInfo ci){if(!AvatarCamera.isAuxiliary(this))AvatarCamera.forwardDirtyArea(x0,y0,z0,x1,y1,z1);}
    @Inject(method="allChanged",at=@At("HEAD"))
    private void pulse$deferSceneSettings(CallbackInfo ci){if(!AvatarCamera.rendering&&!AvatarCamera.isAuxiliary(this))AvatarCamera.invalidate();}
    @Inject(method="applyFrustum",at=@At("HEAD"))
    private void pulse$trackFrustum(CallbackInfo ci){if(AvatarCamera.rendering)CameraTerrainAudit.auxiliaryFrustums++;else CameraTerrainAudit.primaryFrustums++;}
}
