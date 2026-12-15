package ultrafps.pulse.combat.mixin;
import kaptainwutax.seedcrackerX.config.Config;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.combat.SeedFinder;
@Mixin(value=Config.class,remap=false)
public class SeedConfigMixin {
    @Inject(method="load",at=@At("RETURN"))
    private static void pulse$privateConfig(CallbackInfo ci){SeedFinder.privateConfig();}
}
