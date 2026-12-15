package ultrafps.pulse.combat.mixin;

import java.nio.ByteBuffer;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Bound fragmented media before the upstream assembler allocates another buffer. */
@Pseudo
@Mixin(targets="fr.zeffut.mcphone.client.net.PhoneNet$BinAssembler", remap=false)
public abstract class PhoneBinaryLimitMixin {
    @Shadow private ByteBuffer acc;

    @Inject(method="write", at=@At("HEAD"))
    private void pulse$boundMedia(ByteBuffer part, CallbackInfo ci) {
        if ((long)acc.position() + part.remaining() > 8 * 1024 * 1024)
            throw new IllegalArgumentException("Phone media message exceeds 8 MiB");
    }
}
