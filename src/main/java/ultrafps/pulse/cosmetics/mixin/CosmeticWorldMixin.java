package ultrafps.pulse.cosmetics.mixin;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.cosmetics.CosmeticPets;
@Mixin(LevelRenderer.class)
public abstract class CosmeticWorldMixin {
    @Inject(method="submitFeatures",at=@At("TAIL"))
    private void pulse$petModels(LevelRenderState state,SubmitNodeCollector collector,boolean outline,CallbackInfo ci){CosmeticPets.submit(state,collector);}
}
