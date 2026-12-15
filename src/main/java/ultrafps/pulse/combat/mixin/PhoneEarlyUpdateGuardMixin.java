package ultrafps.pulse.combat.mixin;

import java.nio.file.Path;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Blocks the upstream relauncher before it reads or copies any launcher arguments. */
@Pseudo
@Mixin(targets="fr.zeffut.mcphone.update.EarlyUpdate", remap=false)
public abstract class PhoneEarlyUpdateGuardMixin {
    @Inject(method="run", at=@At("HEAD"), cancellable=true)
    private static void pulse$noRelaunch(Path gameDir, Path ownJar, String version, CallbackInfo ci) {
        ci.cancel();
    }
}
