package ultrafps.pulse.combat.mixin;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GlyphRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ultrafps.pulse.ascension.UiQuality;
@Mixin(GlyphRenderState.class)
public abstract class UiFontGlyphMixin {
    @Inject(method="textureSetup",at=@At("HEAD"),cancellable=true)
    private void pulse$smoothUiText(CallbackInfoReturnable<TextureSetup> ci){var view=((GlyphRenderState)(Object)this).renderable().textureView();if(UiQuality.smooth(view))ci.setReturnValue(TextureSetup.singleTextureWithLightmap(view,RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)));}
}
