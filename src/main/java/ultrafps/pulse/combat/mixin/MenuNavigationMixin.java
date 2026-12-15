package ultrafps.pulse.combat.mixin;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;
import ultrafps.pulse.combat.PanelCatalog;
import ultrafps.pulse.combat.TabTransition;
import ultrafps.pulse.gfx.*;
import ultrafps.pulse.screen.PulseMenuScreen;
/** Overlapping panels preserve the original module grid and smooth selection transition. */
@Mixin(value=PulseMenuScreen.class,remap=false)
public abstract class MenuNavigationMixin {
    @Shadow @Final private Draw d;
    @Shadow private Module.Cat category;
    @Shadow private Module open;
    @Shadow private Setting.Key capturing;
    @Shadow private String search,status;
    @Shadow private boolean searchFocus;
    @Shadow private float ui,scroll,targetScroll;
    @Shadow private float px(){throw new AssertionError();}
    @Shadow private float py(){throw new AssertionError();}
    @Shadow private float ph(){throw new AssertionError();}
    @Shadow private float cx0(){throw new AssertionError();}
    @Shadow private float cy0(){throw new AssertionError();}
    @Shadow private float cx1(){throw new AssertionError();}
    @Shadow private float cy1(){throw new AssertionError();}
    @Shadow private void commitEdit(){throw new AssertionError();}
    @Shadow private void click(float pitch){throw new AssertionError();}
    @Unique private final TabTransition pulse$tabs=new TabTransition();
    @Unique private int pulse$panel;
    @Unique private float pulse$cover;
    @Inject(method="menuScale",at=@At("RETURN"),cancellable=true)
    private static void pulse$fitMenu(CallbackInfoReturnable<Float> ci){
        var window=Minecraft.getInstance().getWindow();
        float fit=Math.min(window.getGuiScaledWidth()/440f,window.getGuiScaledHeight()/330f);
        if(fit>0)ci.setReturnValue(Math.min(ci.getReturnValue(),Math.max(.1f,(float)Math.floor(fit*10)/10)));
    }
    @Inject(method="visibleModules",at=@At("HEAD"),cancellable=true)
    private void pulse$filter(CallbackInfoReturnable<List<Module>> ci){
        ci.setReturnValue(Pulse.MODULES.stream().filter(m->PanelCatalog.matches(pulse$panel,m,search)).toList());
    }
    @Inject(method="drawSidebar",at=@At("HEAD"),cancellable=true)
    private void pulse$sidebar(float x,float y,int mouseX,int mouseY,long time,CallbackInfo ci){
        long now=System.nanoTime(); pulse$tabs.select(pulse$panel,now);
        float position=pulse$tabs.position(now),top=y+40,rail=x+11,selectedY=top+position*26;
        pulse$cover=pulse$tabs.remaining(now);
        d.fill(rail,top+8,rail+2,top+216,0xff4a0d09);
        d.fill(rail,top+8,rail+2,selectedY+8,0xffe3251a);
        d.fill(x+16,selectedY-2,x+94,selectedY+20,0xff26272d);
        d.fill(x+16,selectedY+19,x+94,selectedY+20,0xffe3251a);
        d.fill(x+94,selectedY+8,cx0(),selectedY+10,Colors.alpha(0xffe3251a,.6f));
        for(int i=0;i<PanelCatalog.LABELS.length;i++){
            float row=top+i*26;
            boolean hover=mouseX>=x+4&&mouseX<x+94&&mouseY>=row-2&&mouseY<row+20;
            if(hover){if(i!=pulse$panel)d.fill(x+16,row-2,x+94,row+20,0xff1e1f24);status=PanelCatalog.LABELS[i]+" modules - settings are shared across panels";}
            Redstone.lamp(d,rail-2,row+4,6,Math.max(0,1-Math.abs(position-i)));
            d.item(new ItemStack(PanelCatalog.icon(i)),x+20,row+1);
            d.text(PanelCatalog.LABELS[i],x+40,row+6,i==pulse$panel||hover?0xfff0f0f2:0xff9ea1a8,false);
        }
        String version=FabricLoader.getInstance().getModContainer("pulse").map(m->m.getMetadata().getVersion().getFriendlyString()).orElse("");
        d.text("Pulse "+version,x+10,y+ph()-30,0xff63666e,false);ci.cancel();
    }
    @Inject(method="drawGrid",at=@At("RETURN"))
    private void pulse$revealGrid(int mouseX,int mouseY,long time,CallbackInfo ci){
        if(pulse$cover<.005f)return; d.layer();
        int top=Colors.mix(0xff1b1c20,0xff121315,(cy0()-py())/ph());
        int bottom=Colors.mix(0xff1b1c20,0xff121315,(cy1()-py())/ph());
        d.grad(cx0()-2,cy0(),cx1()+4,cy1(),Colors.alpha(top,pulse$cover),Colors.alpha(bottom,pulse$cover));
    }
    @Inject(method="mouseClicked",at=@At("HEAD"),cancellable=true)
    private void pulse$select(MouseButtonEvent event,boolean doubleClick,CallbackInfoReturnable<Boolean> ci){
        if(event.button()!=1)return;double x=event.x()/ui,y=event.y()/ui;
        if(x<px()+4||x>=px()+94)return;
        for(int i=0;i<PanelCatalog.LABELS.length;i++){
            float row=py()+40+i*26;if(y<row-2||y>=row+20)continue;
            capturing=null;commitEdit();searchFocus=false;
            if(i!=pulse$panel||open!=null){pulse$panel=i;category=PanelCatalog.category(i);open=null;scroll=targetScroll=0;pulse$tabs.select(i,System.nanoTime());click(1);}
            ci.setReturnValue(true);return;
        }
    }
}
