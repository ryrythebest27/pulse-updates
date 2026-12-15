package ultrafps.pulse.combat.mixin;

import com.mojang.authlib.minecraft.SessionService;
import java.util.UUID;
import net.minecraft.client.User;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

/** The phone relay supports signed profile certificates; it does not need server-login delegation. */
@Pseudo
@Mixin(targets="fr.zeffut.mcphone.client.net.PhoneNet", remap=false)
public abstract class PhoneSessionGuardMixin {
    @Redirect(method="authenticate", require=0, at=@At(value="INVOKE", target="Lnet/minecraft/client/User;getAccessToken()Ljava/lang/String;"))
    private static String pulse$noTokenRead(User user) { return ""; }

    @Redirect(method="authenticate", require=0, at=@At(value="INVOKE", target="Lcom/mojang/authlib/minecraft/SessionService;joinServer(Ljava/util/UUID;Ljava/lang/String;Ljava/lang/String;)V"))
    private static void pulse$certificateAuthOnly(SessionService service, UUID player, String token, String serverId) {
        // Keep the upstream public-certificate/signature proof, but never join a server at a relay's request.
    }
}
