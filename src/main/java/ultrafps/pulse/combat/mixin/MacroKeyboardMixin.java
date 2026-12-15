package ultrafps.pulse.combat.mixin;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import ultrafps.pulse.combat.Macros;
@Mixin(value=KeyboardHandler.class,priority=1500)
public class MacroKeyboardMixin {
    @Inject(method="keyPress",at=@At("HEAD"),cancellable=true)
    private void pulse$key(long handle,int action,KeyEvent event,CallbackInfo ci){
        var m=Macros.instance;var mc=Minecraft.getInstance();if(m==null||handle!=mc.getWindow().handle()||m.synthetic)return;
        if(m.control(mc,event.key(),action)||m.playing()){ci.cancel();return;}
        String paste=null;
        if(event.isPaste()&&action!=InputConstants.RELEASE){if(!m.text.v)return;if(m.recording())paste=mc.keyboardHandler.getClipboard();}
        m.capture(mc,"key",action,event.key(),event.keycode(),event.modifiers(),0,0,0,0,paste);
    }
    @Inject(method="charTyped",at=@At("HEAD"),cancellable=true)
    private void pulse$char(long handle,CharacterEvent event,CallbackInfo ci){
        var m=Macros.instance;var mc=Minecraft.getInstance();if(m==null||handle!=mc.getWindow().handle()||m.synthetic)return;
        if(m.playing()){ci.cancel();return;}m.capture(mc,"char",0,event.codepoint(),0,0,0,0,0,0,null);
    }
    @Inject(method="getClipboard",at=@At("HEAD"),cancellable=true)
    private void pulse$paste(CallbackInfoReturnable<String> ci){var m=Macros.instance;if(m!=null&&m.synthetic&&m.clipboardOverride!=null)ci.setReturnValue(m.clipboardOverride);}
}
