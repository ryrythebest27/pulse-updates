package ultrafps.pulse.combat.mixin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.combat.Macros;
@Mixin(value=MouseHandler.class,priority=1500)
public class MacroMouseMixin implements ultrafps.pulse.combat.MacroMouseAccess {
    @Shadow private double accumulatedDX;
    @Shadow private double accumulatedDY;
    @Override public void pulse$clearMacroMotion(){accumulatedDX=accumulatedDY=0;}
    @Inject(method="onButton",at=@At("HEAD"),cancellable=true)
    private void pulse$button(long handle,MouseButtonInfo button,int action,CallbackInfo ci){
        var m=Macros.instance;var mc=Minecraft.getInstance();if(m==null||handle!=mc.getWindow().handle()||m.synthetic)return;
        if(m.control(mc,1000+button.button(),action)||m.playing()){ci.cancel();return;}
        m.capture(mc,"button",action,button.button(),0,button.modifiers(),m.cursorX(mc),m.cursorY(mc),0,0,null);
    }
    @Inject(method="onMove",at=@At("HEAD"),cancellable=true)
    private void pulse$move(long handle,double x,double y,double dx,double dy,CallbackInfo ci){
        var m=Macros.instance;var mc=Minecraft.getInstance();if(m==null||handle!=mc.getWindow().handle()||m.synthetic)return;
        if(m.playing()){ci.cancel();return;}
        m.capture(mc,"move",0,0,0,m.currentModifiers(mc),x/mc.getWindow().getScreenWidth(),y/mc.getWindow().getScreenHeight(),dx,dy,null);
    }
    @Inject(method="onScroll",at=@At("HEAD"),cancellable=true)
    private void pulse$scroll(long handle,double x,double y,CallbackInfo ci){
        var m=Macros.instance;var mc=Minecraft.getInstance();if(m==null||handle!=mc.getWindow().handle()||m.synthetic)return;
        if(m.playing()){ci.cancel();return;}
        m.capture(mc,"scroll",0,0,0,m.currentModifiers(mc),m.cursorX(mc),m.cursorY(mc),x,y,null);
    }
}
