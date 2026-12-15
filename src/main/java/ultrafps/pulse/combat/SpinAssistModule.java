package ultrafps.pulse.combat;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Items;
import ultrafps.pulse.Module;
/** Independent switch with the exact settings objects used in the combined controls. */
public final class SpinAssistModule extends Module {
    public static SpinAssistModule instance;
    private long lastFrame;
    public SpinAssistModule(){super("spinassist","360 Assist","Your attack click selects a target. Start a full turn yourself, then slow near the opponent and settle back onto them. Shares target and catch settings with Aim Assist and Combo Assist.",Items.ENDER_PEARL,false,-1,Cat.PVP);
        var a=CombatModules.aim;settings.add(a.catchStrength);settings.add(a.catchWindow);settings.add(a.targets);settings.add(a.lockRange);settings.add(a.pitch);
    }
    @Override protected void onEnable(){ComboAssist.syncPart(1,true);}
    @Override protected void onDisable(){lastFrame=0;SpinAssist.clear();ComboAssist.syncPart(1,false);}
    @Override public void frame(Minecraft mc){
        if(CombatModules.aim.active()){lastFrame=0;return;}
        long now=System.nanoTime();double dt=lastFrame==0?0:Math.min(.05,(now-lastFrame)/1e9);lastFrame=now;CombatActions.assist(mc,dt);
    }
}
