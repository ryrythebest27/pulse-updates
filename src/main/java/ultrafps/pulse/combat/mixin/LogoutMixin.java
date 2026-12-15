package ultrafps.pulse.combat.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.combat.Logouts;

@Mixin(ClientPacketListener.class)
public class LogoutMixin {
    // TAIL runs after vanilla's main-thread check, avoiding network-thread mutations.
    @Inject(method = "handlePlayerInfoRemove", at = @At("TAIL"))
    private void pulse$logout(ClientboundPlayerInfoRemovePacket packet, CallbackInfo ci) {
        if (Logouts.instance != null) Logouts.instance.removed(Minecraft.getInstance(), packet.profileIds());
    }
}
