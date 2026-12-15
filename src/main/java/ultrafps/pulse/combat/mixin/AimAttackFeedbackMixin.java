package ultrafps.pulse.combat.mixin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.combat.RealisticAim;
import ultrafps.pulse.combat.ComboAssist;
@Mixin(MultiPlayerGameMode.class)
public class AimAttackFeedbackMixin {
    @Inject(method="attack",at=@At("HEAD"))
    private void pulse$attempt(Player player,Entity target,CallbackInfo ci){ComboAssist.attempted(Minecraft.getInstance(),target);RealisticAim.attempted(Minecraft.getInstance(),target);}
}
