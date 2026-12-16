package ultrafps.pulse.combat.mixin;

import fr.zeffut.mcphone.client.ui.App;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import ultrafps.pulse.phone.PhoneInput;

/** Built-in phone fields keep native SDL events; only Pulse app dispatch is normalized. */
@Pseudo
@Mixin(targets="fr.zeffut.mcphone.client.ui.PhoneOS",remap=false)
public abstract class PhoneAppInputMixin {
    @Redirect(method="keyPressed",at=@At(value="INVOKE",target="Lfr/zeffut/mcphone/client/ui/App;keyPressed(II)Z"))
    private boolean pulse$appKeys(App app,int key,int modifiers){
        return app.id.startsWith("pulse_")?app.keyPressed(PhoneInput.key(key),PhoneInput.modifiers(modifiers)):app.keyPressed(key,modifiers);
    }
}
