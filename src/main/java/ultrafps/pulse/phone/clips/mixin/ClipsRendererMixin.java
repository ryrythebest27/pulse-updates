package ultrafps.pulse.phone.clips.mixin;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.phone.clips.ClipsClient;

/** Actual26.3 primary render target is render()V, not the older tracker overload. */
@Mixin(GameRenderer.class)
public abstract class ClipsRendererMixin {
    @Inject(method="render()V",at=@At("TAIL"))
    private void pulse$clipsAfterRender(CallbackInfo ci){ClipsClient.render((GameRenderer)(Object)this);}
}
