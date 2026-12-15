package ultrafps.pulse.combat.mixin;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.combat.ShieldGuard;
@Mixin(MultiPlayerGameMode.class)
public class ShieldGuardMixin {
    @Inject(method="releaseUsingItem", at=@At("HEAD"), cancellable=true)
    private void pulse$hold(Player player, CallbackInfo ci) {
        if (player instanceof LocalPlayer local && (ShieldGuard.holding(local)
            || ultrafps.pulse.combat.EndCombatModules.cleanse != null && ultrafps.pulse.combat.EndCombatModules.cleanse.holding(local))) ci.cancel();
    }
}
