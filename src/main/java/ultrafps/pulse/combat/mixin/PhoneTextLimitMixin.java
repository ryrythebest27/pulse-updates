package ultrafps.pulse.combat.mixin;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

/** An oversized relay response terminates its websocket instead of filling Minecraft's heap. */
@Pseudo
@Mixin(targets="fr.zeffut.mcphone.client.net.PhoneNet$1", remap=false)
public abstract class PhoneTextLimitMixin {
    @Redirect(method="onText", at=@At(value="INVOKE", target="Ljava/lang/StringBuilder;append(Ljava/lang/CharSequence;)Ljava/lang/StringBuilder;"))
    private StringBuilder pulse$boundText(StringBuilder buffer, CharSequence part) {
        if ((long)buffer.length() + part.length() > 2 * 1024 * 1024)
            throw new IllegalArgumentException("Phone text message exceeds 2 MiB");
        return buffer.append(part);
    }
}
