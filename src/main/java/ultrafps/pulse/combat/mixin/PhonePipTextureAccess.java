package ultrafps.pulse.combat.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import com.mojang.renderpearl.api.textures.GpuTexture;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
@Mixin(PictureInPictureRenderer.class)
public interface PhonePipTextureAccess {
    @Accessor("texture") GpuTexture pulse$texture();
}
