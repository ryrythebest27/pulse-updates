package ultrafps.pulse.combat.mixin;
import net.minecraft.client.gui.components.PlayerTabOverlay;import net.minecraft.client.multiplayer.PlayerInfo;import net.minecraft.network.chat.Component;import org.spongepowered.asm.mixin.Mixin;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;import ultrafps.pulse.ascension.PulsePresence;
@Mixin(PlayerTabOverlay.class)
public class PulseTabBadgeMixin {
 @Inject(method="getNameForDisplay",at=@At("RETURN"),cancellable=true)
 private void pulse$badge(PlayerInfo info,CallbackInfoReturnable<Component> ci){if(PulsePresence.tab(info.getProfile().id()))ci.setReturnValue(PulsePresence.badge(ci.getReturnValue()));}
}
