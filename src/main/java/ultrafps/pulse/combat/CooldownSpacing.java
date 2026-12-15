package ultrafps.pulse.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/** Predict relative closing speed, then use ordinary walking input on safe ground. */
public final class CooldownSpacing {
    private static Object owner;private static LivingEntity sampled;private static Vec3 position,velocity=Vec3.ZERO;private static int tick;
    public static String status="Movement idle";public static double closingSpeed,desiredGap;
    private CooldownSpacing(){}
    public static void clear(){owner=sampled=null;position=null;velocity=Vec3.ZERO;tick=0;closingSpeed=desiredGap=0;status="Movement idle";}
    public static void observe(Minecraft mc){
        LivingEntity target=AutoHitActions.focus(mc);
        if(target==null||mc.player==null){clear();return;}
        Vec3 next=target.position();
        if(owner!=mc.player||sampled!=target||position==null){clear();owner=mc.player;sampled=target;position=next;tick=mc.player.tickCount;return;}
        int elapsed=mc.player.tickCount-tick;if(elapsed<=0)return;
        Vec3 delta=next.subtract(position);position=next;tick=mc.player.tickCount;
        if(delta.horizontalDistance()>1.5||elapsed>10){velocity=Vec3.ZERO;return;}
        velocity=new Vec3(SpacingPlan.smooth(velocity.x,delta.x*20/elapsed),0,SpacingPlan.smooth(velocity.z,delta.z*20/elapsed));
    }
    public static Vec3 lead(LivingEntity target){
        if(CombatModules.aim==null||!CombatModules.aim.lead.v||sampled!=target)return Vec3.ZERO;
        return velocity.scale(CombatModules.aim.leadTime.v/1000);
    }
    private static boolean safe(Minecraft mc,Vec3 direction){
        Vec3 step=direction.scale(.42);var box=mc.player.getBoundingBox().move(step.x,0,step.z);
        if(!mc.level.noCollision(mc.player,box))return false;
        double feet=box.minY;
        for(double xx:new double[]{box.minX+.04,box.maxX-.04})for(double zz:new double[]{box.minZ+.04,box.maxZ-.04}){
            BlockPos floor=BlockPos.containing(xx,feet-.12,zz);
            if(!mc.level.getFluidState(floor).isEmpty()||mc.level.getBlockState(floor).getCollisionShape(mc.level,floor).isEmpty())return false;
        }return true;
    }
    public static Vec2 input(Minecraft mc,Vec2 manual){
        var m=CombatModules.autoHit;LivingEntity target=AutoHitActions.focus(mc);
        if(m==null||!m.active()||!m.spacing.v||target==null||!CombatActions.playing(mc)||mc.player.isUsingItem()
            ||!mc.player.onGround()||mc.player.isInWater()||mc.player.isInLava()||mc.player.isPassenger()
            ||mc.player.isFallFlying()||mc.player.getAbilities().flying||mc.player.onClimbable()||mc.player.isShiftKeyDown()
            ||!CombatActions.visible(mc,CombatActions.aimPoint(target))){status="Movement paused";return null;}
        Vec3 toward=new Vec3(target.getX()-mc.player.getX(),0,target.getZ()-mc.player.getZ());
        if(toward.horizontalDistance()<.001)return null;toward=toward.normalize();
        double yaw=Math.toRadians(mc.player.getYRot()),sin=Math.sin(yaw),cos=Math.cos(yaw);
        Vec3 intended=new Vec3(manual.x*cos-manual.y*sin,0,manual.y*cos+manual.x*sin);
        double playerSpeed=Math.max(mc.player.getDeltaMovement().dot(toward)*20,intended.dot(toward)*mc.player.getSpeed()*43);
        closingSpeed=Math.max(0,playerSpeed-velocity.dot(toward));
        double gap=Math.sqrt(target.getBoundingBox().distanceToSqr(new Vec3(mc.player.getX(),target.getY(),mc.player.getZ())));
        boolean charged=AutoHitRules.full(mc.player.getAttackStrengthScale(0));
        desiredGap=charged?Math.max(.5,AutoHitActions.range(mc)-.3):SpacingPlan.buffer(m.spacingDistance.v,m.predict.v?closingSpeed:0,m.lookAhead.v/1000);
        double error=gap-desiredGap;
        if(charged&&error<.12){status="In striking range";return null;}
        if(Math.abs(error)<.12){
            status="Holding recovery distance";
            Vec3 lateral=intended.subtract(toward.scale(Math.max(0,intended.dot(toward))));
            return new Vec2((float)(lateral.x*cos+lateral.z*sin),(float)(-lateral.x*sin+lateral.z*cos));
        }
        Vec3 goal=toward.scale(error>0?1:-1);
        // Keep moving out of the gap during recovery; close in normally once charged.
        Vec3 chosen=null;
        for(double angle:new double[]{0,35,-35,65,-65}){
            double a=Math.toRadians(angle),ca=Math.cos(a),sa=Math.sin(a);Vec3 candidate=new Vec3(goal.x*ca-goal.z*sa,0,goal.z*ca+goal.x*sa);
            if(safe(mc,candidate)){chosen=candidate;break;}
        }
        if(chosen==null){status="Stopped at a wall or ledge";return Vec2.ZERO;}
        mc.player.setSprinting(false);status=error>0?"Closing for a charged hit":"Backing away while recovering";
        return new Vec2((float)(chosen.x*cos+chosen.z*sin),(float)(-chosen.x*sin+chosen.z*cos));
    }
}
