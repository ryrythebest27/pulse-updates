package ultrafps.pulse.cosmetics.mixin;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.cosmetics.*;

@Mixin(AvatarRenderer.class)
public abstract class CosmeticAvatarMixin {
    @SuppressWarnings({"rawtypes","unchecked"})
    @Inject(method="<init>",at=@At("TAIL"))
    private void pulse$layer(EntityRendererProvider.Context context,boolean slim,CallbackInfo ci){((CosmeticLayerAccess)(Object)this).pulse$addCosmeticLayer(new CosmeticLayer((AvatarRenderer)(Object)this));}
    @Inject(method="extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",at=@At("TAIL"))
    private void pulse$appearance(Avatar player,AvatarRenderState state,float partial,CallbackInfo ci){var look=CosmeticsClient.look(player.getUUID());((CosmeticHolder)state).pulse$cosmeticLook(look);if(!look.cape().isEmpty()&&!state.chestEquipment.is(Items.ELYTRA))state.showCape=false;}
}
