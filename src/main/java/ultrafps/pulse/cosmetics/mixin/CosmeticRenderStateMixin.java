package ultrafps.pulse.cosmetics.mixin;
import org.spongepowered.asm.mixin.*;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import ultrafps.pulse.cosmetics.*;
@Mixin(AvatarRenderState.class)
public abstract class CosmeticRenderStateMixin implements CosmeticHolder {
    @Unique private CosmeticsLook pulse$look=CosmeticsLook.EMPTY;
    public CosmeticsLook pulse$cosmeticLook(){return pulse$look==null?CosmeticsLook.EMPTY:pulse$look;}
    public void pulse$cosmeticLook(CosmeticsLook look){pulse$look=look;}
}
