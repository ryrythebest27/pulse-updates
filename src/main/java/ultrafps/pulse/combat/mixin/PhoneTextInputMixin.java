package ultrafps.pulse.combat.mixin;

import fr.zeffut.mcphone.client.ui.PhoneOS;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets="fr.zeffut.mcphone.client.PhoneScreen",remap=false)
public abstract class PhoneTextInputMixin {
    private static boolean pulse$app(){var app=PhoneOS.get().current();return app!=null&&app.id.startsWith("pulse_");}
    @ModifyArg(method="tick",at=@At(value="INVOKE",target="Lfr/zeffut/mcphone/compat/Sys;textInput(Lnet/minecraft/client/gui/screens/Screen;Z)V"),index=1)
    private boolean pulse$enableTyping(boolean fieldFocused){return fieldFocused||pulse$app();}
    @Inject(method="charTyped",at=@At("HEAD"),cancellable=true)
    private void pulse$unicode(CharacterEvent event,CallbackInfoReturnable<Boolean> ci){
        int cp=event.codepoint();var os=PhoneOS.get();
        if(pulse$app()&&os.focus==null&&Character.isSupplementaryCodePoint(cp)){
            for(char part:Character.toChars(cp))os.charTyped(part);ci.setReturnValue(true);
        }
    }
}
