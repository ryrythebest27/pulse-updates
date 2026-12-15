package ultrafps.pulse.combat.mixin;
import kaptainwutax.seedcrackerX.finder.FinderQueue;
import kaptainwutax.seedcrackerX.cracker.storage.DataStorage;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.combat.SeedFinder;
@Mixin(value=FinderQueue.class,remap=false)
public class SeedCollectionMixin {
    @Inject(method="onChunkData",at=@At("HEAD"),cancellable=true)
    private void pulse$gate(Level world,ChunkPos pos,CallbackInfo ci){if(!SeedFinder.collecting())ci.cancel();}
}
