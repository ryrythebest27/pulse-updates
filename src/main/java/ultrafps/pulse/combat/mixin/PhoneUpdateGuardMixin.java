package ultrafps.pulse.combat.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Pulse keeps the reviewed phone dependency pinned, including on a fresh installation. */
@Pseudo
@Mixin(targets="fr.zeffut.mcphone.update.UpdateManager", remap=false)
public abstract class PhoneUpdateGuardMixin {
    @Inject(method={"tick", "check"}, at=@At("HEAD"), cancellable=true)
    private static void pulse$pinPhone(CallbackInfo ci) { ci.cancel(); }
}
