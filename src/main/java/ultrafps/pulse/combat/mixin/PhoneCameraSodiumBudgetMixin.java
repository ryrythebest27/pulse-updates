package ultrafps.pulse.combat.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ultrafps.pulse.phone.AvatarCamera;
/** Optional pinned-Sodium hook: config and primary terrain worker counts remain unchanged. */
@Pseudo @Mixin(targets="net.caffeinemc.mods.sodium.client.render.chunk.compile.executor.ChunkBuilder",remap=false)
public abstract class PhoneCameraSodiumBudgetMixin {
    @Inject(method="getThreadCount()I",at=@At("RETURN"),cancellable=true)
    private static void pulse$boundedAuxiliaryBuilders(CallbackInfoReturnable<Integer> ci){if(AvatarCamera.rendering)ci.setReturnValue(Math.clamp(ci.getReturnValue(),1,2));}
}
