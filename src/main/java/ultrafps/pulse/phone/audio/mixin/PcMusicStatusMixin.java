package ultrafps.pulse.phone.audio.mixin;

import fr.zeffut.mcphone.client.music.Party;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ultrafps.pulse.phone.audio.PcMusicReceiver;

@Pseudo
@Mixin(targets="fr.zeffut.mcphone.client.apps.MusicApp",remap=false)
public abstract class PcMusicStatusMixin {
    @Inject(method="remoteStatus",at=@At("HEAD"),cancellable=true)
    private void pulse$receiverProblem(Party party,CallbackInfoReturnable<String> ci){if(party!=null&&"pc".equals(party.remoteKind())){String problem=PcMusicReceiver.problem();if(problem!=null)ci.setReturnValue(problem);}}
}
