package ultrafps.pulse.combat.mixin;
import java.util.List;
import net.minecraft.client.multiplayer.KnownPacksManager;
import net.minecraft.server.packs.repository.KnownPack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import ultrafps.pulse.combat.VanillaIdentity;
@Mixin(KnownPacksManager.class)
public class IdentityPacksMixin {
    @ModifyVariable(method="trySelectingPacks", at=@At("HEAD"), argsOnly=true)
    private List<KnownPack> pulse$packs(List<KnownPack> requested) { return VanillaIdentity.packs(requested); }
}
