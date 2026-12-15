package ultrafps.pulse.combat.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.combat.ProjectileBoosts;

@Mixin(LocalPlayer.class)
public class ProjectileBoostSyncMixin {
    @Inject(method="sendChanges", at=@At("HEAD"))
    private void pulse$bowRotation(CallbackInfo ci) { ProjectileBoosts.beforeSendChanges((LocalPlayer)(Object)this); }
    @Inject(method="sendChanges", at=@At("TAIL"))
    private void pulse$launchAfterMovement(CallbackInfo ci) {
        LocalPlayer player = (LocalPlayer)(Object)this;
        ProjectileBoosts.afterSendChanges(player);
        ultrafps.pulse.combat.SuperSpear.afterSendChanges(player);
    }
}
