package ultrafps.pulse.combat.mixin;
import java.util.concurrent.ExecutorService;
import dev.xpple.seedmapper.thread.LocatorThreadHelper;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** The upstream cached pool otherwise keeps the JVM alive until its idle timeout. */
@Mixin(value=LocatorThreadHelper.class,remap=false)
public class MapperShutdownMixin {
    @Shadow @Final private static ExecutorService locatingExecutor;
    @Inject(method="<clinit>",at=@At("RETURN"))
    private static void pulse$shutdown(CallbackInfo ci){
        ClientLifecycleEvents.CLIENT_STOPPING.register(client->locatingExecutor.shutdownNow());
    }
}
