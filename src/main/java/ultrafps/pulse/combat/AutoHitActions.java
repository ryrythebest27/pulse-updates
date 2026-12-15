package ultrafps.pulse.combat;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;

public final class AutoHitActions {
    private static final AutoHitTiming timing=new AutoHitTiming(System.nanoTime());
    private static Object owner,world;
    private static LivingEntity lastTarget;
    private static int nextJump=-1;private static boolean jumping;
    public static String status="Waiting for a target";
    private AutoHitActions(){}
    public static void register(){ClientTickEvents.END_CLIENT_TICK.register(mc->{if(CombatModules.autoHit!=null)CombatModules.autoHit.refreshRange(mc);CooldownSpacing.observe(mc);});}
    public static void reset(){timing.reset();owner=world=null;lastTarget=null;nextJump=-1;jumping=false;status="Waiting for a target";}
    private static boolean restricted(Minecraft mc){var p=mc.player;return p.isInWater()||p.isInLava()||p.onClimbable()||p.isMobilityRestricted()||p.isPassenger()||p.isFallFlying()||p.getAbilities().flying||p.isSwimming();}
    public static boolean criticalWindow(Minecraft mc){return AutoHitRules.falling(mc.player.onGround(),mc.player.fallDistance,mc.player.getDeltaMovement().y,restricted(mc));}
    public static double reachLimit(Minecraft mc){return mc.player==null?(ReachActions.enabled()?CombatModules.reach.distance.v:3):CombatActions.meleeRange(mc);}
    public static double range(Minecraft mc){return Math.min(CombatModules.autoHit.range.v,reachLimit(mc));}
    public static boolean central(AABB box,Vec3 eye,Vec3 direction,double range,double tolerance){
        double width=box.getXsize(),depth=box.getZsize(),height=box.getYsize();
        double t=RealisticAimModel.clamp(tolerance,.15,1),centerY=box.minY+height*.56;
        AABB core=new AABB(box.minX+width*(1-t)/2,Math.max(box.minY,centerY-height*t/2),box.minZ+depth*(1-t)/2,
            box.maxX-width*(1-t)/2,Math.min(box.maxY,centerY+height*t/2),box.maxZ-depth*(1-t)/2);
        // Range is checked against the actual outer hit surface. The inner test only checks alignment.
        Vec3 end=eye.add(direction.scale(range+Math.max(height,Math.max(width,depth))+1));
        return core.contains(eye)||core.clip(eye,end).isPresent();
    }
    public static EntityHitResult pick(Minecraft mc){
        var settings=CombatModules.autoHit;double range=range(mc);Vec3 eye=mc.player.getEyePosition(),view=mc.player.getViewVector(1),end=eye.add(view.scale(range));
        if(!settings.crosshair.v){
            LivingEntity best=null;double bestAngle=Double.MAX_VALUE;Vec3 bestPoint=null;
            for(var entity:mc.level.getEntitiesOfClass(LivingEntity.class,mc.player.getBoundingBox().inflate(range),e->true)){
                if(!CombatActions.targetAllowed(mc,entity,!ComboAssist.enabled()?settings.targets.v:CombatModules.aim.targets.v)||ComboAssist.enabled()&&entity!=ComboAssist.target(mc))continue;
                Vec3 point=ReachActions.hitPoint(mc,entity);if(eye.distanceToSqr(point)>range*range||!CombatActions.visible(mc,point))continue;
                double angle=Math.toDegrees(Math.acos(RealisticAimModel.clamp(view.dot(CombatActions.aimPoint(entity).subtract(eye).normalize()),-1,1)));
                if(angle<=settings.fov.v/2&&angle<bestAngle){best=entity;bestPoint=point;bestAngle=angle;}
            }
            return best==null?null:new EntityHitResult(best,bestPoint);
        }
        var block=mc.level.clip(new ClipContext(eye,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,mc.player));
        double nearest=block.getType()==HitResult.Type.MISS?range*range:eye.distanceToSqr(block.getLocation());
        if(mc.hitResult instanceof EntityHitResult hit&&!(hit.getEntity() instanceof LivingEntity))nearest=Math.min(nearest,eye.distanceToSqr(hit.getLocation()));
        EntityHitResult result=null;
        for(var entity:mc.level.getEntitiesOfClass(LivingEntity.class,mc.player.getBoundingBox().expandTowards(view.scale(range)).inflate(1),e->true)){
            if(entity==mc.player||!entity.isPickable()||entity.isSpectator())continue;
            AABB box=entity.getBoundingBox();Vec3 point=box.contains(eye)?eye:box.clip(eye,end).orElse(null);
            if(point==null)continue;double distance=eye.distanceToSqr(point);
            if(distance<=nearest){nearest=distance;result=CombatActions.targetAllowed(mc,entity,!ComboAssist.enabled()?settings.targets.v:CombatModules.aim.targets.v)&&(!ComboAssist.enabled()||entity==ComboAssist.target(mc))?new EntityHitResult(entity,point):null;}
        }
        // Check centering after finding the first entity, so a nearer body cannot be bypassed.
        if(result!=null&&settings.natural.v&&!central(result.getEntity().getBoundingBox(),eye,view,range,settings.tolerance.v/100))return null;
        return result;
    }
    public static LivingEntity focus(Minecraft mc){
        if(ComboAssist.enabled())return ComboAssist.target(mc);
        var aimed=CombatActions.currentAimLock(mc);if(aimed!=null)return aimed;
        return mc.player!=null&&mc.level==world&&CombatActions.targetAllowed(mc,lastTarget,CombatModules.autoHit.targets.v)&&mc.player.distanceToSqr(lastTarget)<256?lastTarget:null;
    }
    public static void tick(Minecraft mc){
        var settings=CombatModules.autoHit;
        if(ComboAssist.enabled()&&ComboAssist.target(mc)==null){status="Hit a target once to start the combo";timing.loseTarget();return;}
        if(!CombatActions.playing(mc)||mc.player.isUsingItem()||mc.options.keyAttack.isDown()||mc.mouseHandler.isLeftPressed()||RealisticAim.yielding()||SpinAssist.turning()){
            timing.loseTarget();jumping=false;status="Paused for manual control";return;
        }
        if(owner!=mc.player||world!=mc.level){reset();owner=mc.player;world=mc.level;}
        if(mc.player.onGround()&&mc.player.tickCount>=nextJump)jumping=false;
        EntityHitResult hit=pick(mc);if(hit==null){if(!jumping)timing.loseTarget();status="Waiting for a centered target";return;}
        double time=System.nanoTime()/1e9;
        boolean ready=timing.ready(hit.getEntity().getId(),time,settings.natural.v,settings.reaction.v,10);
        if(!AutoHitRules.full(mc.player.getAttackStrengthScale(0))){status="Waiting for 100% attack charge";return;}
        if(!ready){status="Waiting for reaction timing";return;}
        var held=mc.player.getMainHandItem();var piercing=held.get(net.minecraft.core.component.DataComponents.PIERCING_WEAPON);
        boolean critical=settings.criticals.v!=0&&piercing==null;
        if(critical&&!criticalWindow(mc)){
            status="Waiting for a falling critical";
            if(settings.criticals.v==2&&mc.player.onGround()&&!restricted(mc)&&!mc.player.isShiftKeyDown()&&mc.player.tickCount>=nextJump
                &&mc.level.noCollision(mc.player,mc.player.getBoundingBox().expandTowards(0,1.25,0))){
                mc.player.jumpFromGround();nextJump=mc.player.tickCount+12;jumping=true;status="Jumping, then waiting to fall";
            }return;
        }
        HitResult previous=mc.hitResult;var previousEntity=mc.crosshairPickEntity;
        try{
            mc.hitResult=hit;mc.crosshairPickEntity=hit.getEntity();
            CombatActions.lockFromAttack(mc,(LivingEntity)hit.getEntity());
            CombatActions.beforeAttack(mc,hit.getEntity(),critical);
            if(!AutoHitRules.full(mc.player.getAttackStrengthScale(0))||critical&&(!criticalWindow(mc)||mc.player.isSprinting()))return;
            var attacking=mc.player.getMainHandItem();var stab=attacking.get(net.minecraft.core.component.DataComponents.PIERCING_WEAPON);
            if(stab!=null)mc.gameMode.piercingAttack(attacking.getAttackAnimation(),stab);
            else{mc.gameMode.attack(mc.player,hit.getEntity());mc.player.swing(InteractionHand.MAIN_HAND,attacking.getAttackAnimation(),false);mc.player.connection.send(net.minecraft.network.protocol.game.ServerboundPunchPacket.INSTANCE);}
            lastTarget=(LivingEntity)hit.getEntity();timing.attacked(time,settings.natural.v,10);status=critical?"Fully charged falling hit":"Fully charged hit";
        }finally{CombatActions.afterAttack(mc);mc.hitResult=previous;mc.crosshairPickEntity=previousEntity;}
    }
}
