package ultrafps.pulse.combat.mixin;
import dev.xpple.seedmapper.seedmap.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.combat.MapDataAccess;
import ultrafps.pulse.combat.MapPerformance;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import it.unimi.dsi.fastutil.objects.ObjectSet;
import dev.xpple.seedmapper.config.Configs;
import java.util.Optional;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=SeedMapRenderer.class,remap=false)
public class MapRenderMixin {
    @Shadow @Final private SeedMapData seedMapData;
    @Shadow @Final private ObjectSet<SeedMapRenderer.FeatureWidget> featureWidgets;
    // Hiding an icon is a visibility choice, not a reason to discard its widget.
    // Keeping in-bounds markers makes toggling them back on immediate.
    @WrapOperation(method="drawFeatureIcons",at=@At(value="INVOKE",target="Lit/unimi/dsi/fastutil/objects/ObjectIterator;remove()V"))
    private void pulse$keepHidden(ObjectIterator<?> iterator,Operation<Void> original){}
    @Inject(method="getFeatureWidgetAt",at=@At("HEAD"),cancellable=true)
    private void pulse$visibleHit(double x,double y,CallbackInfoReturnable<Optional<SeedMapRenderer.FeatureWidget>> ci){
        ci.setReturnValue(featureWidgets.stream().filter(w->Configs.ToggledFeatures.contains(w.feature()))
            .filter(w->x>=w.x()&&x<=w.x()+w.width()&&y>=w.y()&&y<=w.y()+w.height()).findAny());
    }
    @Inject(method="renderFeatures",at=@At("HEAD"))
    private void pulse$budget(GuiGraphicsExtractor graphics,int x,int y,float partial,CallbackInfo ci){((MapDataAccess)(Object)seedMapData).pulse$begin();}
    // The original uses the full screen width/height as a radius, requesting far
    // more tiles than can be visible. Keep one extra tile for centering/rotation.
    @ModifyArg(method={"renderBiomes","renderSlimeChunks","renderFeatures"},at=@At(value="INVOKE",target="Ljava/lang/Math;ceilDiv(II)I",ordinal=0),index=0)
    private int pulse$horizontalRadius(int size){return MapPerformance.enabledNow()?(size+1)/2:size;}
    @ModifyArg(method={"renderBiomes","renderSlimeChunks","renderFeatures"},at=@At(value="INVOKE",target="Ljava/lang/Math;ceilDiv(II)I",ordinal=1),index=0)
    private int pulse$verticalRadius(int size){return MapPerformance.enabledNow()?(size+1)/2:size;}
}
