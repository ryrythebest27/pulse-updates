package ultrafps.pulse.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;

/** Independently implemented movement profiles; all distances use Minecraft blocks and ticks. */
public final class FunModules {
    public static Tactical tactical;
    public static BunnyHop bunny;
    public static AirCurve curve;
    public static StepAssist step;
    public static DolphinHop dolphin;
    public static Parkour parkour;
    private FunModules() {}
    public static void resetMomentum(){if(tactical!=null)tactical.owner=null;}
    public static void register(){
        tactical=Pulse.add(new Tactical());bunny=Pulse.add(new BunnyHop());curve=Pulse.add(new AirCurve());
        step=Pulse.add(new StepAssist());dolphin=Pulse.add(new DolphinHop());parkour=Pulse.add(new Parkour());
    }
    public static boolean available(LocalPlayer p){
        return MovementModules.available(Minecraft.getInstance(),p)&&!MovementModules.flight.active()
            &&!p.input.keyPresses.shift()&&!p.isUsingItem();
    }
    private static boolean moving(Input keys){return keys.forward()!=keys.backward()||keys.left()!=keys.right();}
    public static Vec3 accelerate(Vec3 current,Vec3 wish,double limit,double acceleration){
        double along=current.x*wish.x+current.z*wish.z;
        double add=Math.min(Math.max(0,limit-along),acceleration);
        return new Vec3(current.x+wish.x*add,0,current.z+wish.z*add);
    }
    public static Vec3 cap(Vec3 flat,double limit){
        double length=Math.hypot(flat.x,flat.z);return length>limit?flat.scale(limit/length):flat;
    }
    public static Vec3 movement(LocalPlayer p,Vec3 original){
        if(tactical==null||!available(p)||p.isInWater()||p.isInLava()||p.onClimbable()){
            if(tactical!=null)tactical.owner=null;return original;
        }
        Input keys=p.input.keyPresses;
        Vec3 wish=MovementModules.horizontal(keys,p.getYRot(),1),flat=new Vec3(original.x,0,original.z);
        if(tactical.active()){
            boolean continuous=tactical.owner==p&&tactical.tick==p.tickCount-1&&p.position().distanceToSqr(tactical.position)<9;
            if(continuous&&p.hurtTime==0)flat=tactical.velocity;
            if(p.horizontalCollision)flat=Vec3.ZERO;
            double max=tactical.speed.v/20;
            boolean val=tactical.profile.v==1;
            if(p.onGround()){
                flat=flat.scale(Math.exp(-(val?34:11)/20.0));
                if(wish.lengthSqr()>0){
                    if(flat.dot(wish)<0)flat=flat.scale(val?.15:.4);
                    flat=accelerate(flat,wish,max,(val?105:65)/400.0);
                }
                flat=cap(flat,max);
                if(flat.lengthSqr()<.000001)flat=Vec3.ZERO;
            }else if(wish.lengthSqr()>0){
                flat=accelerate(flat,wish,max*(val?.25:.45),tactical.air.v*(val?.4:1)/400);
                flat=cap(flat,max*tactical.momentum.v);
            }
            tactical.owner=p;tactical.tick=p.tickCount;tactical.position=p.position();tactical.velocity=flat;
        }else{
            tactical.owner=null;
            if(curve.active()&&!p.onGround()&&wish.lengthSqr()>0){
                double length=Math.hypot(flat.x,flat.z),angle=Math.atan2(flat.z,flat.x),target=Math.atan2(wish.z,wish.x);
                double diff=Math.atan2(Math.sin(target-angle),Math.cos(target-angle));
                double turn=Math.toRadians(curve.turn.v)/20;
                angle+=Math.clamp(diff,-turn,turn);
                flat=new Vec3(Math.cos(angle)*length,0,Math.sin(angle)*length);
            }else return original;
        }
        Vec3 result=new Vec3(flat.x,original.y,flat.z);p.setDeltaMovement(result);return result;
    }
    public static boolean autoJump(LocalPlayer p){
        if(bunny==null||!available(p)||!moving(p.input.keyPresses)||p.onClimbable()||p.isInLava())return false;
        if(p.isInWater()){
            if(!dolphin.active()||!p.input.keyPresses.forward())return false;
            if(p.getDeltaMovement().y<dolphin.lift.v/20)p.setDeltaMovement(p.getDeltaMovement().x,dolphin.lift.v/20,p.getDeltaMovement().z);
            return true;
        }
        if(!p.onGround())return false;
        if(bunny.active()&&(!bunny.hold.v||p.input.keyPresses.jump()))return true;
        if(parkour.active()&&!p.horizontalCollision){
            Vec3 dir=MovementModules.horizontal(p.input.keyPresses,p.getYRot(),parkour.lookAhead.v);
            var support=p.getBoundingBox().deflate(.08,0,.08).move(dir.x,-.12,dir.z);
            boolean gap=p.level().noCollision(p,support);
            boolean headroom=p.level().noCollision(p,p.getBoundingBox().move(0,.65,0));
            return gap&&headroom;
        }
        return false;
    }
    public static void inputTick(LocalPlayer p){
        if(!autoJump(p))return;
        Input k=p.input.keyPresses;
        p.input.keyPresses=new Input(k.forward(),k.backward(),k.left(),k.right(),true,k.shift(),k.sprint());
    }
    public static float stepHeight(LocalPlayer p,float vanilla){
        return step!=null&&step.active()&&available(p)&&!p.isInWater()&&!p.isInLava()&&!p.onClimbable()?Math.max(vanilla,(float)step.height.v):vanilla;
    }
    public static final class Tactical extends Module {
        public final Setting.Choice profile=choice("profile","Movement profile","CS2-style preserves more momentum; Valorant-style stops and counter-strafes faster. These are Minecraft approximations.",0,"CS2-style","Valorant-style");
        public final Setting.Num speed=num("speed","Ground speed","Maximum grounded speed. Flight takes priority; this profile takes priority over Speed and Air Curve.",6,1,20,.25," blocks/s");
        public final Setting.Num air=num("air","Air acceleration","How strongly strafing can add speed along your movement direction while airborne.",12,0,60,1," blocks/s²");
        public final Setting.Num momentum=num("momentum","Air speed cap","Maximum airborne speed as a multiple of ground speed.",1.6,1,3,.1,"x");
        private LocalPlayer owner;private int tick;private Vec3 velocity=Vec3.ZERO,position=Vec3.ZERO;
        Tactical(){super("tacspeed","CS2 / Valorant Movement","Acceleration, friction, counter-strafing and air momentum inspired by tactical shooters. Normal gravity and block collisions remain. Adjustable speed; server acceptance varies.",Items.LEATHER_BOOTS,false,-1,Cat.SURVIVAL);}
        @Override protected void onDisable(){owner=null;}
    }
    public static final class BunnyHop extends Module {
        public final Setting.Bool hold=bool("hold","Hold Jump","Keep Jump held to bounce on each landing while moving. Turn off for automatic hopping whenever moving.",true);
        BunnyHop(){super("bunnyhop","Bunny Hop","Bounce immediately on landing while moving. Works with CS2 / Valorant Movement. Sneaking or using an item pauses it.",Items.RABBIT_FOOT,false,-1,Cat.SURVIVAL);}
    }
    public static final class AirCurve extends Module {
        public final Setting.Num turn=num("turn","Steering speed","Turn existing air momentum toward your WASD direction without changing camera yaw or adding speed. Pauses while Speed or CS2 movement controls velocity.",180,30,720,15," degrees/s");
        AirCurve(){super("aircurve","Air Curve","Curve jumps toward your movement keys. Keeps current horizontal speed and normal gravity; does not move your camera.",Items.FEATHER,false,-1,Cat.SURVIVAL);}
    }
    public static final class StepAssist extends Module {
        public final Setting.Num height=num("height","Step height","Walk up collision shapes up to this height without jumping. Servers may correct steps above normal height.",1,.6,2,.1," blocks");
        StepAssist(){super("stepassist","Step Assist","Walk up full blocks smoothly. Uses collision-based stepping with headroom checks; no permanent attribute changes.",Items.OAK_STAIRS,false,-1,Cat.SURVIVAL);}
    }
    public static final class DolphinHop extends Module {
        public final Setting.Num lift=num("lift","Upward speed","Upward swimming impulse while holding Forward. Hold Sneak to dive normally.",5,1,10,.25," blocks/s");
        DolphinHop(){super("dolphinhop","Dolphin Hop","Rise and leap out of water while moving forward. Swimming and normal gravity resume after leaving the water.",Items.TROPICAL_FISH,false,-1,Cat.SURVIVAL);}
    }
    public static final class Parkour extends Module {
        public final Setting.Num lookAhead=num("lookahead","Edge anticipation","Look this distance ahead for missing support. Jumping does not guarantee reaching the next platform.",.65,.3,1.3,.05," blocks");
        Parkour(){super("parkour","Parkour Assist","Auto-jump at platform edges while moving, when there is headroom. Hold Sneak to approach an edge without jumping.",Items.SLIME_BLOCK,false,-1,Cat.SURVIVAL);}
    }
}
