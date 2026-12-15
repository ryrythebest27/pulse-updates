package ultrafps.pulse.combat.mixin;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.combat.schematic.SchematicRenderer;
@Mixin(LevelRenderer.class)
public class SchematicWorldMixin {
    @Inject(method="submitFeatures",at=@At("TAIL"))
    private void pulse$schematics(LevelRenderState state,SubmitNodeCollector collector,boolean outline,CallbackInfo ci){SchematicRenderer.submit(state,collector);}
}
