package ultrafps.pulse.combat.mixin;
import com.google.gson.JsonObject;
import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.ascension.PulseBadgeDiscovery;
@Pseudo @Mixin(targets="fr.zeffut.mcphone.client.net.Online",remap=false)
public abstract class PulseBadgeRelayMixin {
    @Inject(method="handle",at=@At("RETURN"))
    private void pulse$nearby(String type,JsonObject body,CallbackInfo ci){if(type.equals("nearby"))PulseBadgeDiscovery.receive(body);}
}
