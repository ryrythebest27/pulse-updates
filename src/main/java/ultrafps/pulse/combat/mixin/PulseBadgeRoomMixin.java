package ultrafps.pulse.combat.mixin;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ultrafps.pulse.ascension.PulseBadgeDiscovery;
@Pseudo @Mixin(targets="fr.zeffut.mcphone.client.net.Presence",remap=false)
public abstract class PulseBadgeRoomMixin {
    @Inject(method="serverKey",at=@At("RETURN"),cancellable=true)
    private static void pulse$room(Minecraft mc,CallbackInfoReturnable<String> ci){String key=PulseBadgeDiscovery.serverKey(mc);if(key!=null)ci.setReturnValue(key);}
}
