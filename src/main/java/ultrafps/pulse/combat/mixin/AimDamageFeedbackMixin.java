package ultrafps.pulse.combat.mixin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.combat.RealisticAim;
import ultrafps.pulse.combat.ComboAssist;
@Mixin(ClientPacketListener.class)
public class AimDamageFeedbackMixin {
    @Inject(method="handleDamageEvent",at=@At("TAIL"))
    private void pulse$confirmed(ClientboundDamageEventPacket packet,CallbackInfo ci){
        Minecraft mc=Minecraft.getInstance();if(mc.level==null||mc.player==null)return;
        var source=packet.getSource(mc.level);ComboAssist.confirmed(mc,mc.level.getEntity(packet.entityId()),source.getEntity(),source.getDirectEntity());RealisticAim.confirmed(mc,mc.level.getEntity(packet.entityId()),source.getEntity(),source.getDirectEntity());
    }
}
