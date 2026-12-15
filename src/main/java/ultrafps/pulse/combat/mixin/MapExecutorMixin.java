package ultrafps.pulse.combat.mixin;
import dev.xpple.seedmapper.thread.SeedMapExecutor;
import dev.xpple.seedmapper.config.Configs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import ultrafps.pulse.combat.MapPerformance;
@Mixin(value=SeedMapExecutor.class,remap=false)
public class MapExecutorMixin {
    @ModifyArg(method="<init>",at=@At(value="INVOKE",target="Ljava/util/concurrent/Executors;newFixedThreadPool(I)Ljava/util/concurrent/ExecutorService;"),index=0)
    private int pulse$workers(int original){MapPerformance.configure();return MapPerformance.enabledNow()?Configs.SeedMapThreads:original;}
}
