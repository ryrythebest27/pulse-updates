package ultrafps.pulse.combat.mixin;
import net.minecraft.client.renderer.entity.EntityRenderer;import net.minecraft.client.renderer.entity.state.EntityRenderState;import net.minecraft.world.entity.Entity;import net.minecraft.world.entity.player.Player;import org.spongepowered.asm.mixin.Mixin;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;import ultrafps.pulse.ascension.PulsePresence;
@Mixin(EntityRenderer.class)
public class PulseNameBadgeMixin {
 @Inject(method="extractNameTags(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;FDD)V",at=@At("RETURN"))
 private void pulse$badge(Entity entity,EntityRenderState state,float partial,double range,double below,CallbackInfo ci){if(entity instanceof Player&&state.nameTag!=null&&PulsePresence.name(entity.getUUID()))state.nameTag=PulsePresence.badge(state.nameTag);}
}
