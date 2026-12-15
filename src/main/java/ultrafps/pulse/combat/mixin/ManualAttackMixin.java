package ultrafps.pulse.combat.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ultrafps.pulse.combat.CombatActions;

@Mixin(Minecraft.class)
public abstract class ManualAttackMixin {
    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void pulseCombat$pick(CallbackInfoReturnable<Boolean> ci) {
        Minecraft mc = (Minecraft) (Object) this;
        CombatActions.prepareManualClick(mc);
        if (CombatActions.blockManualClick(mc)) {
            CombatActions.finishManualClick(mc);
            ci.setReturnValue(false);
        }
    }

    @Redirect(method = "startAttack", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;attack(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)V"))
    private void pulseCombat$manualHit(MultiPlayerGameMode mode, Player player, Entity target) {
        Minecraft mc = (Minecraft) (Object) this;
        try {
            CombatActions.beforeAttack(mc, target);
            mode.attack(player, target);
        } finally {
            CombatActions.afterAttack(mc);
        }
    }

    @Inject(method = "startAttack", at = @At("RETURN"))
    private void pulseCombat$restore(CallbackInfoReturnable<Boolean> ci) {
        CombatActions.finishManualClick((Minecraft) (Object) this);
    }
}
