package ultrafps.pulse.combat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.*;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;

/** Playful movement with explicit activation, normal collisions and no damage cancellation. */
public final class FunExtras {
    public static Dash dash;public static WallKick wall;public static Glider glide;public static ChargedLeap leap;public static Orbit orbit;
    private static LocalPlayer owner;private static boolean jumpWasDown;
    private FunExtras(){}
    public static void register(){dash=Pulse.add(new Dash());wall=Pulse.add(new WallKick());glide=Pulse.add(new Glider());leap=Pulse.add(new ChargedLeap());orbit=Pulse.add(new Orbit());}
    public static boolean usable(LocalPlayer p){return FunModules.available(p)&&!p.isInWater()&&!p.isInLava()&&!p.onClimbable();}
    public static boolean inputTick(LocalPlayer p){
        boolean down=p.input.keyPresses.jump(),edge=down&&!jumpWasDown;jumpWasDown=down;
        if(owner!=p){owner=p;jumpWasDown=down;if(dash!=null){dash.clear();leap.clear();wall.next=0;orbit.target=null;}return false;}
        if(wall==null||!wall.active()||!usable(p)||!edge||p.onGround()||p.tickCount<wall.next)return false;
        Vec3 away=Vec3.ZERO;double amount=.13;
        for(Vec3 direction:new Vec3[]{new Vec3(amount,0,0),new Vec3(-amount,0,0),new Vec3(0,0,amount),new Vec3(0,0,-amount)})
            if(!p.level().noCollision(p,p.getBoundingBox().deflate(.01,.1,.01).move(direction)))away=away.subtract(direction);
        if(away.lengthSqr()<.00001)return false;
        Vec3 kick=away.normalize().scale(wall.outward.v/20);
        wall.velocity=kick;wall.until=p.tickCount+2;
        p.setDeltaMovement(kick.x,wall.up.v/20,kick.z);FunModules.resetMomentum();wall.next=p.tickCount+wall.delay.i();return true;
    }
    public static Vec3 orbitVelocity(Vec3 position,Vec3 target,double radius,double speed,int direction){
        Vec3 delta=position.subtract(target).multiply(1,0,1);double distance=delta.length();
        if(distance<.05)return Vec3.ZERO;
        Vec3 radial=delta.scale(1/distance),tangent=new Vec3(-radial.z*direction,0,radial.x*direction);
        return FunModules.cap(tangent.scale(speed).add(radial.scale(Math.clamp((radius-distance)*.15,-speed*.7,speed*.7))),speed);
    }
    public static Vec3 movement(LocalPlayer p,Vec3 original){
        if(dash==null||!usable(p)){if(dash!=null){dash.until=0;dash.held=Module.held(dash.activate);leap.start=-1;leap.until=0;leap.held=Module.held(leap.activate);orbit.target=null;}return original;}
        Vec3 result=original;
        if(dash.active()&&p.tickCount<dash.until)result=new Vec3(dash.velocity.x,original.y,dash.velocity.z);
        else if(wall.active()&&p.tickCount<wall.until)result=new Vec3(wall.velocity.x,original.y,wall.velocity.z);
        else if(leap.active()&&p.tickCount<leap.until)result=new Vec3(leap.velocity.x,original.y,leap.velocity.z);
        else if(orbit.active()&&Module.held(orbit.activate)&&orbit.target!=null){
            Player target=orbit.target;
            if(validTarget(p,target,orbit.range.v)){
                Vec3 flat=orbitVelocity(p.position(),target.position(),orbit.radius.v,orbit.speed.v/20,orbit.direction.v==0?1:-1);
                result=new Vec3(flat.x,original.y,flat.z);
            }else orbit.target=null;
        }
        if(glide.active()&&!p.onGround()&&p.input.keyPresses.jump()&&result.y< -glide.descent.v/20)result=new Vec3(result.x,-glide.descent.v/20,result.z);
        if(result.x!=original.x||result.z!=original.z)FunModules.resetMomentum();
        p.setDeltaMovement(result);return result;
    }
    private static boolean validTarget(LocalPlayer p,Player target,double range){return target!=p&&target.isAlive()&&!target.isRemoved()&&!target.isSpectator()&&!Friends.isFriend(target)&&!p.isAlliedTo(target)&&p.distanceToSqr(target)<=range*range&&p.hasLineOfSight(target);}
    public static final class Dash extends Module {
        public final Setting.Key activate=keySetting("activate","Dash key","Bind a key, enable this module, then tap that key to burst along WASD (or forward if no direction is held).",-1);
        public final Setting.Num speed=num("speed","Burst speed","Horizontal dash speed; walls still stop you.",12,3,25,.5," blocks/s");
        public final Setting.Num duration=num("duration","Burst length","How many ticks the burst lasts.",4,1,10,1," ticks");
        public final Setting.Num cooldown=num("cooldown","Recharge","Time between bursts.",1.5,.2,8,.1," s");
        private boolean held;private int next,until;private Vec3 velocity=Vec3.ZERO;
        Dash(){super("dash","Dash","A short sideways, backward or forward burst on your bound Dash key. Pauses in menus, water and while using items. Normal collision and server movement rules apply.",Items.WIND_CHARGE,false,-1,Cat.SURVIVAL,Cat.PVP);}
        @Override public void tick(Minecraft mc){boolean now=Module.held(activate),pressed=now&&!held;held=now;
            if(mc.player==null||!usable(mc.player)){until=0;return;}
            if(pressed&&mc.player.tickCount>=next){velocity=MovementModules.horizontal(mc.player.input.keyPresses,mc.player.getYRot(),speed.v/20);
                if(velocity.lengthSqr()==0){double yaw=Math.toRadians(mc.player.getYRot());velocity=new Vec3(-Math.sin(yaw)*speed.v/20,0,Math.cos(yaw)*speed.v/20);}
                until=mc.player.tickCount+duration.i();next=mc.player.tickCount+(int)(cooldown.v*20);}}
        void clear(){held=false;next=until=0;velocity=Vec3.ZERO;}
        @Override protected void onDisable(){clear();}
    }
    public static final class WallKick extends Module {
        public final Setting.Num up=num("up","Upward kick","Vertical launch speed when a fresh Jump press touches a wall.",8,3,14,.5," blocks/s");
        public final Setting.Num outward=num("outward","Outward kick","Horizontal push away from the wall.",6,1,14,.5," blocks/s");
        public final Setting.Num delay=num("delay","Kick interval","Release and press Jump again for each wall kick.",6,2,20,1," ticks");
        private int next,until;private Vec3 velocity=Vec3.ZERO;
        WallKick(){super("wallkick","Wall Kick","Press Jump again while airborne and touching a solid wall to spring away. A wall kick takes priority over Air Jump on that press.",Items.RABBIT_HIDE,false,-1,Cat.SURVIVAL);}
    }
    public static final class Glider extends Module {
        public final Setting.Num descent=num("descent","Descent speed","Hold Jump while falling to limit local downward speed. Does not grant Slow Falling or clear accumulated fall distance.",3,1,10,.25," blocks/s");
        Glider(){super("glider","Glider","Hold Jump to drift down slowly while steering with your existing movement. No elytra required locally; servers may correct it. Landing can still hurt.",Items.PHANTOM_MEMBRANE,false,-1,Cat.SURVIVAL);}
    }
    public static final class ChargedLeap extends Module {
        public final Setting.Key activate=keySetting("activate","Charge key","Hold this bound key on the ground; release to leap in your facing direction. Leaving the ground or opening a menu cancels the charge.",-1);
        public final Setting.Num duration=num("duration","Full charge time","Ticks to reach maximum launch strength.",25,5,60,1," ticks");
        public final Setting.Num forward=num("forward","Full forward speed","Horizontal launch at full charge.",11,2,22,.5," blocks/s");
        public final Setting.Num upward=num("upward","Full upward speed","Vertical launch at full charge.",11,4,18,.5," blocks/s");
        private int start=-1,next,until;private boolean held;private Vec3 velocity=Vec3.ZERO;
        ChargedLeap(){super("chargedleap","Charged Leap","Charge on the ground, release for a spring-like forward leap. Adjustable strength. Does not cancel fall damage; plan a landing before releasing.",Items.SLIME_BALL,false,-1,Cat.SURVIVAL);}
        @Override public void tick(Minecraft mc){boolean down=Module.held(activate);
            if(mc.player==null||!usable(mc.player)){start=-1;until=0;held=down;return;}
            if(!mc.player.onGround()){start=-1;held=down;return;}
            int now=mc.player.tickCount;if(down&&!held&&now>=next)start=now;
            if(!down&&held&&start>=0){double power=Math.clamp((now-start)/duration.v,.2,1),yaw=Math.toRadians(mc.player.getYRot());
                velocity=new Vec3(-Math.sin(yaw)*forward.v*power/20,0,Math.cos(yaw)*forward.v*power/20);until=now+3;
                mc.player.setDeltaMovement(velocity.x,upward.v*power/20,velocity.z);FunModules.resetMomentum();start=-1;next=now+10;}
            held=down;
        }
        void clear(){start=-1;held=false;next=until=0;}
        @Override protected void onDisable(){clear();}
    }
    public static final class Orbit extends Module {
        public final Setting.Key activate=keySetting("activate","Orbit key","Aim at a player and hold this bound key to circle them. Release to stop. Never attacks for you.",-1);
        public final Setting.Num radius=num("radius","Orbit radius","Preferred horizontal separation from the selected player.",3.5,2,8,.25," blocks");
        public final Setting.Num speed=num("speed","Orbit speed","Horizontal circling speed. Dash takes priority.",5,1,14,.5," blocks/s");
        public final Setting.Num range=num("range","Release distance","Drop the target beyond this distance or when line of sight is lost.",12,4,24,1," blocks");
        public final Setting.Choice direction=choice("direction","Direction","Choose the direction of circling.",0,"Clockwise","Counter-clockwise");
        private Player target;
        Orbit(){super("orbitstrafe","Orbit Strafe","Hold your Orbit key while aiming at a player to circle them without turning the camera. Honors Friends and team checks. Use Void Guard near island edges; collisions still apply.",Items.ENDER_EYE,false,-1,Cat.PVP,Cat.SURVIVAL);}
        @Override public void tick(Minecraft mc){if(mc.player==null||!usable(mc.player)||!Module.held(activate)){target=null;return;}
            Vec3 start=mc.player.getEyePosition(),end=start.add(mc.player.getViewVector(1).scale(range.v));double nearest=range.v*range.v;
            for(Player p:mc.level.players())if(validTarget(mc.player,p,range.v)){
                var hit=p.getBoundingBox().inflate(.1).clip(start,end);
                if(hit.isPresent()&&start.distanceToSqr(hit.get())<nearest){target=p;nearest=start.distanceToSqr(hit.get());}
            }
            if(target!=null&&!validTarget(mc.player,target,range.v))target=null;}
        @Override protected void onDisable(){target=null;}
    }
}
