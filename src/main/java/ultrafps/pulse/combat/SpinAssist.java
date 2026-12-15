package ultrafps.pulse.combat;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import static ultrafps.pulse.combat.RealisticAimModel.*;

public final class SpinAssist {
    private static final SpinCatch model=new SpinCatch();private static final Spring yaw=new Spring(),pitch=new Spring();
    private static Object owner;private static LivingEntity target;private static long mouseAt;private static boolean held;
    private SpinAssist(){}
    private static double now(){return System.nanoTime()/1e9;}
    public static void clear(){model.reset();owner=target=null;mouseAt=0;held=false;yaw.reset();pitch.reset();}
    public static boolean enabled(){return SpinAssistModule.instance!=null&&SpinAssistModule.instance.active();}
    public static boolean turning(){return enabled()&&model.turning(now());}
    public static SpinCatch.Motion mouse(Minecraft mc,double rawX,double rawY){
        LivingEntity locked=CombatActions.currentAimLock(mc);if(!enabled()||!CombatActions.playing(mc)||locked==null){clear();return new SpinCatch.Motion(rawX,rawY);}
        if(owner!=mc.player||target!=locked){clear();owner=mc.player;target=locked;}
        long nano=System.nanoTime();double dt=mouseAt==0?1/120.0:Math.max(.001,Math.min(.1,(nano-mouseAt)/1e9));mouseAt=nano;
        float[] desired=CombatActions.angles(mc.player.getEyePosition(),CombatActions.aimPoint(locked));
        var motion=model.filter(mc.player.getYRot(),mc.player.getXRot(),desired[0],desired[1],rawX*.15,rawY*.15,dt,nano/1e9,CombatModules.aim.catchWindow.v,CombatModules.aim.catchStrength.v/100);
        return new SpinCatch.Motion(motion.yaw()/.15,CombatModules.aim.pitch.v?motion.pitch()/.15:rawY);
    }
    public static boolean frame(Minecraft mc,LivingEntity locked,double dt){
        if(!enabled()||owner!=mc.player||target!=locked){if(held)RealisticAim.resetCamera(mc);clear();return false;}
        double time=now();if(!model.turning(time)&&!model.catching(time)){if(held)RealisticAim.resetCamera(mc);held=false;return false;}
        held=true;RealisticAim.resetCamera(mc);
        if(model.turning(time))return true;
        float[] desired=CombatActions.angles(mc.player.getEyePosition(),CombatActions.aimPoint(locked));
        double speed=CombatModules.aim.speed.v;mc.player.setYRot(mc.player.getYRot()+(float)yaw.step(wrap(desired[0]-mc.player.getYRot()),dt,speed));
        if(CombatModules.aim.pitch.v)mc.player.setXRot((float)clamp(mc.player.getXRot()+pitch.step(desired[1]-mc.player.getXRot(),dt,speed*.8),-90,90));
        return true;
    }
}
