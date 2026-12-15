package ultrafps.pulse.combat.mixin;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import org.spongepowered.asm.mixin.injection.callback.*;
import ultrafps.pulse.Module;
import ultrafps.pulse.Setting;
import ultrafps.pulse.combat.SettingsHelp;
import ultrafps.pulse.gfx.Draw;
import ultrafps.pulse.screen.PulseMenuScreen;
@Mixin(value=PulseMenuScreen.class,remap=false)
public abstract class SettingHelpMixin {
    @Shadow @Final private Draw d;
    @Shadow private float cx0(){throw new AssertionError();}
    @Shadow private float cx1(){throw new AssertionError();}
    @Shadow private float cy0(){throw new AssertionError();}
    @Shadow private float cy1(){throw new AssertionError();}
    @Unique private Setting pulse$help;
    @Unique private float pulse$helpY;
    @Inject(method="drawDetail",at=@At("HEAD"))
    private void pulse$reset(Module m,int mx,int my,long time,CallbackInfo ci){pulse$help=null;}
    @ModifyArgs(method="drawDetail",at=@At(value="INVOKE",target="Lultrafps/pulse/screen/PulseMenuScreen;settingRow(Lultrafps/pulse/Setting;FFFIIFF)F"))
    private void pulse$space(Args args){if(SettingsHelp.text(args.get(0))!=null)args.set(2,(float)args.get(2)-15);}
    @Inject(method="settingRow",at=@At("RETURN"))
    private void pulse$question(Setting s,float x0,float x1,float y,int mx,int my,float top,float bottom,CallbackInfoReturnable<Float> ci){
        if(SettingsHelp.text(s)==null||y+20<top||y>bottom)return;
        float x=x1+4;boolean hot=mx>=x-2&&mx<x+11&&my>=Math.max(top,y+1)&&my<Math.min(bottom,y+19);
        d.fill(x-1,y+3,x+10,y+17,hot?0xff543d43:0xff292c33);d.text("?",x+2,y+6,hot?0xfff7d098:0xffaeb8c9,true);
        if(hot){pulse$help=s;pulse$helpY=y;}
    }
    @Inject(method="drawDetail",at=@At("RETURN"))
    private void pulse$tooltip(Module m,int mx,int my,long time,CallbackInfo ci){
        if(pulse$help==null)return;var font=Minecraft.getInstance().font;int w=(int)Math.min(270,cx1()-cx0()-12);
        var lines=font.split(Component.literal(SettingsHelp.text(pulse$help)),w-16);float h=27+lines.size()*10;
        float x=cx1()-w-2,y=Math.max(cy0(),Math.min(pulse$helpY+21,cy1()-h));d.noScissor();d.layer();d.fill(x+2,y+2,x+w+2,y+h+2,0xaa000000);d.fill(x,y,x+w,y+h,0xff202630);d.outline(x,y,x+w,y+h,1,0xffd6858c);
        d.text(pulse$help.name,x+8,y+7,0xfff7d098,true);int row=0;for(var line:lines)d.text(line,x+8,y+22+row++*10,0xffedf0f5,false);
    }
}
