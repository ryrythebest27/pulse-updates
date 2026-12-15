package ultrafps.pulse.combat.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.combat.CombatModules;

@Mixin(MultiPlayerGameMode.class)
public abstract class CriticalMassMixin {
    @Inject(method = "attack", at = @At("HEAD"))
    private void pulse$criticalMass(Player player, Entity target, CallbackInfo ci) {
        if (CombatModules.criticalMass != null)
            CombatModules.criticalMass.beforeAttack(Minecraft.getInstance(), target);
    }
}
