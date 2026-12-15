package ultrafps.pulse.combat.mixin;
import com.mojang.datafixers.util.Pair;
import dev.xpple.seedmapper.command.CustomClientCommandSource;
import dev.xpple.seedmapper.command.arguments.SeedResolutionArgument.SeedResolution.Method;
import dev.xpple.seedmapper.util.SeedIdentifier;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ultrafps.pulse.combat.SeedFinder;
@Mixin(value=CustomClientCommandSource.class,remap=false)
public class MapperSeedMixin {
    @Inject(method="getSeed(Ldev/xpple/seedmapper/command/CustomClientCommandSource;)Lcom/mojang/datafixers/util/Pair;",at=@At("HEAD"),cancellable=true)
    private static void pulse$savedSeed(CustomClientCommandSource source,CallbackInfoReturnable<Pair<Method,SeedIdentifier>> ci){
        if(source!=null&&source.getMeta("seed")!=null)return;
        Long seed=SeedFinder.knownSeed(Minecraft.getInstance());
        if(seed!=null)ci.setReturnValue(Pair.of(Method.SAVED_SEEDS_CONFIG,new SeedIdentifier(seed)));
    }
}
