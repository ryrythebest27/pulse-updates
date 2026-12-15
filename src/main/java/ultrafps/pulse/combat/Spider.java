package ultrafps.pulse.combat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import ultrafps.pulse.Module;
import ultrafps.pulse.Setting;
public final class Spider extends Module {
    public static Spider instance;
    public final Setting.Num speed=num("speed","Climb speed","Upward speed while pushing against a wall. Server movement limits still apply.",4,1,10,.25," blocks/s");
    public final Setting.Bool jump=bool("jump","Require Jump","Only climb while holding Jump. Sneak always pauses climbing.",true);
    public Spider(){super("spider","Spider","Climb solid walls by moving into them and holding Jump. Release or Sneak to stop. Normal collision remains; servers may correct the movement.",Items.SPIDER_EYE,false,-1,Cat.SURVIVAL);}
    public static Vec3 movement(LocalPlayer p,Vec3 motion){
        var s=instance;if(s==null||!s.active()||!MovementModules.available(Minecraft.getInstance(),p)||MovementModules.flight.active()||p.isInWater()||p.isInLava()||p.isUsingItem()||p.input.keyPresses.shift()||s.jump.v&&!p.input.keyPresses.jump())return motion;
        Vec3 direction=MovementModules.horizontal(p.input.keyPresses,p.getYRot(),.13);if(direction.lengthSqr()==0||p.level().noCollision(p,p.getBoundingBox().deflate(.01,.1,.01).move(direction)))return motion;
        Vec3 result=new Vec3(motion.x,Math.max(motion.y,s.speed.v/20),motion.z);p.setDeltaMovement(result);return result;
    }
}
