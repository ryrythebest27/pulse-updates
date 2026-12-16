package ultrafps.pulse.phone.audio.mixin;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.phone.audio.PcMusicReceiver;

/** Receiver only; host capture and all voice/microphone code retain their original behavior. */
@Pseudo
@Mixin(targets="fr.zeffut.mcphone.client.music.PcStream",remap=false)
public abstract class PcReceiverMixin {
    @Inject(method="playLoop",at=@At("HEAD"),cancellable=true)
    private static void pulse$realOutput(CallbackInfo ci){ci.cancel();PcMusicReceiver.play();}
    @Inject(method="listen",at=@At("HEAD"))
    private static void pulse$listening(boolean on,CallbackInfo ci){PcMusicReceiver.listeningFromHook(on);}
    @Inject(method="ensurePlayer",at=@At("HEAD"),cancellable=true)
    private static void pulse$retryBackoff(CallbackInfo ci){if(!PcMusicReceiver.canStart())ci.cancel();}
}
