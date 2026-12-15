package ultrafps.pulse.combat.mixin;
import dev.xpple.seedmapper.util.SeedDatabaseHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=SeedDatabaseHelper.class,remap=false)
public class MapperPrivacyMixin {
    @Inject(method="fetchSeeds",at=@At("HEAD"),cancellable=true)
    private static void pulse$noFetch(CallbackInfo ci){ci.cancel();}
}
