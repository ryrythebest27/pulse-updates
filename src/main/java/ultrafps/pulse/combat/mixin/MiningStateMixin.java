package ultrafps.pulse.combat.mixin;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import ultrafps.pulse.combat.MiningStateAccess;
@Mixin(MultiPlayerGameMode.class)
public abstract class MiningStateMixin implements MiningStateAccess {
    @Shadow private int destroyDelay;
    public void pulse$clearMiningDelay() { destroyDelay=0; }
}
