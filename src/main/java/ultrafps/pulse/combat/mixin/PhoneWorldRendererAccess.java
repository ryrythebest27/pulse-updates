package ultrafps.pulse.combat.mixin;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;
@Mixin(GameRenderer.class)
public interface PhoneWorldRendererAccess {
    @Mutable @Accessor("mainRenderTarget") void pulse$target(RenderTarget target);
    @Invoker("extractWindow") void pulse$window();
    @Invoker("extractOptions") void pulse$options();
    @Invoker("extractCamera") void pulse$camera(DeltaTracker delta,float partial);
    @Accessor("lightmapRenderStateExtractor") LightmapRenderStateExtractor pulse$lightExtractor();
}
