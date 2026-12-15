package ultrafps.pulse.combat.mixin;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.state.level.*;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.phone.PhoneHook;
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class PhoneOffhandMixin {
    @Inject(method="submitArmWithItem",at=@At("HEAD"),cancellable=true)
    private void pulse$occupiedHand(PlayerRenderState player,FirstPersonHandsAndItemsRenderState state,float partial,float pitch,InteractionHand hand,float attack,ItemStack stack,float height,PoseStack pose,SubmitNodeCollector collector,int light,CallbackInfo ci){if(PhoneHook.installed()&&hand==InteractionHand.OFF_HAND&&fr.zeffut.mcphone.client.PhoneState.isVisible()&&!fr.zeffut.mcphone.client.PhoneState.isFocused())ci.cancel();}
}
