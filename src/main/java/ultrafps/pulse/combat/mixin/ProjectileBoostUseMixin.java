package ultrafps.pulse.combat.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ultrafps.pulse.combat.ProjectileBoosts;
import ultrafps.pulse.combat.SuperSpear;

@Mixin(MultiPlayerGameMode.class)
public class ProjectileBoostUseMixin {
    @Inject(method="useItem", at=@At("HEAD"), cancellable=true)
    private void pulse$superPearl(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> ci) {
        if (SuperSpear.deferUse(player, hand) || ProjectileBoosts.deferPearl(player, hand)) ci.setReturnValue(InteractionResult.CONSUME);
    }
    @Inject(method="useItem", at=@At("RETURN"))
    private void pulse$superSpear(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> ci) {
        if (ci.getReturnValue().consumesAction() && player instanceof LocalPlayer local) SuperSpear.used(local, hand);
    }
    @Inject(method="releaseUsingItem", at=@At("HEAD"), cancellable=true)
    private void pulse$railgun(Player player, CallbackInfo ci) {
        if (ProjectileBoosts.deferBow(player)) ci.cancel();
    }
}
