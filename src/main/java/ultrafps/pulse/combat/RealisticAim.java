package ultrafps.pulse.combat;

import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import ultrafps.pulse.combat.RealisticAimModel.*;

/** Adapts the tracking model to the current player and server-confirmed melee damage. */
public final class RealisticAim {
    private static LivingEntity target;
    private static Entity owner;
    private static final RealisticAimModel model=new RealisticAimModel(System.nanoTime());
    private static final Spring yawSpring=new Spring(),pitchSpring=new Spring();
    private static final TurnYield turn=new TurnYield();
    private record Pending(LivingEntity entity,Region region,double at){}
    private static final ArrayDeque<Pending> pending=new ArrayDeque<>();
    private static Situation situation=Situation.STILL;
    private RealisticAim(){}
    private static double now(){return System.nanoTime()/1e9;}
    public static boolean enabled(){return CombatModules.aim!=null&&CombatModules.aim.active()&&CombatModules.aim.realistic.v;}
    public static boolean yielding(){return enabled()&&turn.active();}
    public static Region selectedRegion(){return model.region();}
    public static int streak(){return model.streak();}
    public static void resetCamera(Minecraft mc){yawSpring.reset();pitchSpring.reset();turn.reset();if(mc.player!=null)turn.wrote(mc.player.getYRot(),mc.player.getXRot());}
    public static void clear(){target=null;owner=null;pending.clear();turn.reset();yawSpring.reset();pitchSpring.reset();}
    public static void track(Minecraft mc,LivingEntity entity,double elapsed){
        double time=now();
        if(entity!=target||owner!=mc.player){clear();owner=mc.player;target=entity;model.reset(time);}
        if(elapsed<=0)return;
        var box=entity.getBoundingBox();Vec3 eye=mc.player.getEyePosition(),center=box.getCenter(),velocity=entity.getDeltaMovement();
        Vec3 direction=center.subtract(eye).normalize();double lateral=Math.abs(velocity.x*direction.z-velocity.z*direction.x)*20;
        situation=new Situation(center.distanceTo(eye),center.y-eye.y,velocity.y,lateral,!entity.onGround());
        Point point=model.update(elapsed,situation,time);
        Vec3 location=new Vec3(box.minX+box.getXsize()*point.x(),box.minY+box.getYsize()*point.y(),box.minZ+box.getZsize()*point.z());
        location=location.add(CooldownSpacing.lead(entity));
        if(!CombatActions.visible(mc,location)){model.preferBody(time);yawSpring.reset();pitchSpring.reset();return;}
        float[] desired=CombatActions.angles(eye,location);float yaw=mc.player.getYRot(),pitch=mc.player.getXRot();
        boolean wasYielding=turn.active();
        if(CombatModules.aim.allowSpin.v&&turn.observe(yaw,pitch,desired[0],desired[1],elapsed,time,CombatModules.aim.fov.v)){
            yawSpring.reset();pitchSpring.reset();turn.wrote(yaw,pitch);return;
        }
        if(!CombatModules.aim.allowSpin.v)turn.reset();
        if(wasYielding){yawSpring.reset();pitchSpring.reset();}
        double influence=turn.manual()>.8?.38:1,speed=CombatModules.aim.speed.v;
        mc.player.setYRot(yaw+(float)(yawSpring.step(RealisticAimModel.wrap(desired[0]-yaw),elapsed,speed)*influence));
        if(CombatModules.aim.pitch.v)mc.player.setXRot((float)RealisticAimModel.clamp(pitch+pitchSpring.step(desired[1]-pitch,elapsed,speed*.82)*influence,-90,90));
        else pitchSpring.reset();
        turn.wrote(mc.player.getYRot(),mc.player.getXRot());
    }
    public static void attempted(Minecraft mc,Entity entity){
        if(!enabled()||!(entity instanceof LivingEntity living)||!CombatActions.playing(mc))return;
        CombatActions.lockFromAttack(mc,living);
        if(living!=target){clear();target=living;owner=mc.player;model.reset(now());}
        Vec3 eye=mc.player.getEyePosition(),point=eye.add(mc.player.getViewVector(1).scale(32));
        point=living.getBoundingBox().clip(eye,point).orElse(CombatActions.aimPoint(living));
        if(mc.hitResult instanceof EntityHitResult hit&&hit.getEntity()==living&& !CombatModules.silentAim.active())point=hit.getLocation();
        double fraction=(point.y-living.getBoundingBox().minY)/Math.max(.01,living.getBoundingBox().getYsize());
        double time=now();while(!pending.isEmpty()&&time-pending.getFirst().at()>1.2)pending.removeFirst();
        while(pending.size()>=12)pending.removeFirst();pending.addLast(new Pending(living,RealisticAimModel.classify(fraction),time));
    }
    public static void confirmed(Minecraft mc,Entity victim,Entity cause,Entity direct){
        if(!enabled()||cause!=mc.player||direct!=mc.player)return;
        double time=now();Pending match=null;
        for(var hit:pending)if(hit.entity()==victim&&time-hit.at()<=1.2){match=hit;break;}
        if(match==null)return;
        while(!pending.isEmpty()){var removed=pending.removeFirst();if(removed==match)break;}
        if(victim==target&&owner==mc.player)model.hit(match.region(),situation,time);
    }
}
