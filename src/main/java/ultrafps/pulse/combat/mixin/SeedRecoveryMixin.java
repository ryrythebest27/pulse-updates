package ultrafps.pulse.combat.mixin;
import kaptainwutax.seedcrackerX.cracker.storage.DataStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.combat.SeedFinder;
@Mixin(value=DataStorage.class,remap=false)
public class SeedRecoveryMixin {
    @Inject(method="tick",at=@At("HEAD"),cancellable=true)
    private void pulse$gate(CallbackInfo ci){if(!SeedFinder.collecting())ci.cancel();}
}
