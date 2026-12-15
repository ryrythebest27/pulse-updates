package ultrafps.pulse.combat.mixin;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.ClientBrandRetriever;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import ultrafps.pulse.combat.VanillaIdentity;
@Mixin(ClientBrandRetriever.class)
public class IdentityBrandMixin {
    @ModifyReturnValue(method="getClientModName", at=@At("RETURN"))
    private static String pulse$brand(String original) { return VanillaIdentity.brand(original); }
}
