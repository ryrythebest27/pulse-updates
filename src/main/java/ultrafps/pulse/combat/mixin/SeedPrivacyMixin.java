package ultrafps.pulse.combat.mixin;
import kaptainwutax.seedcrackerX.util.Database;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(value=Database.class,remap=false)
public class SeedPrivacyMixin {
    @Inject(method="fetchSeeds",at=@At("HEAD"),cancellable=true)
    private static void pulse$noFetch(CallbackInfo ci){ci.cancel();}
    @Inject(method="handleDatabaseCall",at=@At("HEAD"),cancellable=true)
    private static void pulse$noUpload(Long seed,CallbackInfo ci){ci.cancel();}
    @Inject(method="joinFakeServerForAuth",at=@At("HEAD"),cancellable=true)
    private static void pulse$noAuth(CallbackInfoReturnable<Component> ci){ci.setReturnValue(Component.literal("Pulse keeps seed recovery local; online submissions are disabled."));}
}
