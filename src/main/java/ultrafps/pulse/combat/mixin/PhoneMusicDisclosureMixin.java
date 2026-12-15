package ultrafps.pulse.combat.mixin;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

/** Correct the upstream caption: a PC listening session transmits output audio. */
@Pseudo
@Mixin(targets="fr.zeffut.mcphone.client.apps.MusicApp", remap=false)
public abstract class PhoneMusicDisclosureMixin {
    @ModifyConstant(method="pc", require=0, constant=@Constant(stringValue="Le son reste sur ton PC. En écoute en groupe, tes amis voient ce que tu écoutes."))
    private String pulse$describeSharing(String previous) {
        return "Listen together shares your PC output audio with joined listeners. Stop or leave the session to stop sharing.";
    }
}
