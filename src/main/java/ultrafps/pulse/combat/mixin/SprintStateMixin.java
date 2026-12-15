package ultrafps.pulse.combat.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import ultrafps.pulse.combat.SprintStateAccess;

@Mixin(LocalPlayer.class)
public abstract class SprintStateMixin implements SprintStateAccess {
    @Shadow private boolean wasSprinting;
    public boolean pulse$sentSprint() { return wasSprinting; }
    public void pulse$sentSprint(boolean value) { wasSprinting = value; }
}
