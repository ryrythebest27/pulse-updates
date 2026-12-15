package menutests;
import java.lang.reflect.*;
import java.util.*;
import com.github.cubiomes.Cubiomes;
import dev.xpple.seedmapper.config.Configs;
import dev.xpple.seedmapper.seedmap.*;
import dev.xpple.seedmapper.util.SeedIdentifierWithDimension;
import it.unimi.dsi.fastutil.objects.ObjectSet;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec2;
import ultrafps.pulse.combat.*;
public final class MenuGameChecks implements ClientModInitializer {
    private int ticks,checks;private boolean failed;private TitleScreen title;
    private void check(boolean ok,String message){checks++;System.out.println("MENU_TEST "+(ok?"PASS ":"FAIL ")+message);if(!ok)failed=true;}
    private Button button(String key){return title.children().stream().filter(c->c instanceof Button).map(c->(Button)c).filter(b->b.getMessage().getContents() instanceof TranslatableContents text&&text.getKey().equals(key)).findFirst().orElseThrow();}
    private void shot(Minecraft mc,String name){Screenshot.grab(mc.gameDirectory,name,mc.gameRenderer.mainRenderTarget(),1,c->{});}
    private void mapCheck()throws Exception{
        var renderer=new SeedMapRenderer(new SeedIdentifierWithDimension(12345,Cubiomes.MC_26_3(),0,Map.of(),0),BlockPos.ZERO,Vec2.ZERO,()->0,()->0);
        renderer.seedMapWidth=400;renderer.seedMapHeight=300;renderer.centerX=200;renderer.centerY=150;
        var widget=renderer.createFeatureWidget(MapFeature.VILLAGE,BlockPos.ZERO);
        Field f=SeedMapRenderer.class.getDeclaredField("featureWidgets");f.setAccessible(true);
        ObjectSet<SeedMapRenderer.FeatureWidget> widgets=(ObjectSet<SeedMapRenderer.FeatureWidget>)f.get(renderer);widgets.add(widget);
        Configs.ToggledFeatures.remove(MapFeature.VILLAGE);
        Method draw=SeedMapRenderer.class.getDeclaredMethod("drawFeatureIcons",net.minecraft.client.gui.GuiGraphicsExtractor.class);draw.setAccessible(true);draw.invoke(renderer,new Object[]{null});
        check(widgets.size()==1,"Disabling a map icon retains its existing marker");
        check(renderer.getFeatureWidgetAt(200,150).isEmpty(),"Disabled map icons cannot be clicked");
        Configs.ToggledFeatures.add(MapFeature.VILLAGE);
        check(renderer.getFeatureWidgetAt(200,150).isPresent(),"Re-enabling a map icon restores it immediately");
        renderer.close();
    }
    public void onInitializeClient(){ClientTickEvents.END_CLIENT_TICK.register(mc->{
        if(mc.gui.overlay()!=null)return;
        int t=++ticks;
        try{
            if(t==5){
                mc.options.pauseOnLostFocus=false;mc.options.screenEffectScale().set(1.0);
                mapCheck();
                title=new TitleScreen(false);mc.gui.setScreen(title);
            }
            if(t==20){check(title.children().stream().anyMatch(c->c instanceof Button b&&b.getMessage().getString().equals("pulse.")),"Bottom-right footer is exactly pulse.");shot(mc,"menu-title.png");}
            if(t==30){button("menu.singleplayer").onPress(null);check(mc.gui.screen()!=title,"Singleplayer navigates immediately without an animation");}
            if(t==35){System.out.println("MENU_TEST RESULT="+!failed+" CHECKS="+checks);mc.stop();}
        }catch(Throwable error){failed=true;error.printStackTrace();System.out.println("MENU_TEST RESULT=false tick="+t);mc.stop();}
    });}
}


