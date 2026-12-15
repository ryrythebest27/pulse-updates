package ultrafps.pulse.combat.mixin;
import java.util.function.Supplier;
import net.minecraft.client.gui.font.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.ascension.UiQuality;
@Mixin(FontTexture.class)
public abstract class UiFontTextureMixin {
    @Inject(method="<init>",at=@At("TAIL"))
    private void pulse$uiFont(Supplier<String> label,GlyphRenderTypes types,boolean colored,CallbackInfo ci){if(label.get().startsWith("pulse:ui"))UiQuality.register(((FontTexture)(Object)this).getTextureView());}
}
