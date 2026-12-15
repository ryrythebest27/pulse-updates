package ultrafps.pulse.combat;
import java.util.Arrays;
public final class Combat527Checks {
 static int checks;static void check(boolean pass,String name){if(!pass)throw new AssertionError(name);checks++;System.out.println("PASS "+name);}
 public static void main(String[] args){
  check(!AutoHitRules.full(.95f)&&!AutoHitRules.full(.99999f),"Partial attack charge is always rejected");check(AutoHitRules.full(1),"Exactly full charge permits readiness");check(!AutoHitRules.full(Float.NaN),"Invalid charge is rejected");
  check(AutoHitRules.falling(false,.1,-.08,false),"A real falling critical window is accepted");check(!AutoHitRules.falling(true,.1,-.1,false),"Grounded attacks cannot satisfy critical mode");check(!AutoHitRules.falling(false,.1,.1,false),"Ascending movement waits for falling");check(!AutoHitRules.falling(false,.1,-.1,true),"Restricted movement cannot satisfy critical mode");
  for(double direction:new double[]{1,-1}){SpinCatch catchAim=new SpinCatch();double yaw=0;boolean caught=false;for(int i=0;i<30;i++){double now=i*.02;var move=catchAim.filter(yaw,0,0,0,30*direction,0,.02,now,45,.75);if(Math.abs(yaw)<270)check(Math.abs(move.yaw()-30*direction)<1e-8,"Manual spin begins without braking "+direction+" / "+i);yaw+=move.yaw();if(catchAim.catching(now)){caught=true;check(Math.abs(RealisticAimModel.wrap(yaw))<=1.50001,"Mouse inertia stays within the opponent catch window");}}
   check(caught,"A complete turn is caught in direction "+direction);
  }
  SpinCatch highFps=new SpinCatch();double yaw=0;boolean caught=false;for(int i=0;i<180;i++){double now=i/120.0;var step=highFps.filter(yaw,0,0,0,3,0,1/120.0,now,45,.75);yaw+=step.yaw();if(highFps.catching(now)){caught=true;break;}}check(caught,"High-frame-rate three-degree inputs still detect and catch a 360");
  SpinCatch small=new SpinCatch();double smallYaw=0;for(int i=0;i<10;i++){var motion=small.filter(smallYaw,0,0,0,2,0,.02,i*.02,45,.75);check(motion.yaw()==2,"Ordinary small turns are not braked");smallYaw+=2;}
  check(Arrays.equals(AttributeSwap.slots(1,2,false,3),new int[]{0,1}),"Two selected hotbar slots map correctly");check(Arrays.equals(AttributeSwap.slots(2,5,true,9),new int[]{1,4,8}),"Three selected hotbar slots map correctly");check(AttributeSwap.slots(1,1,false,3).length==0,"Duplicate slots are rejected");check(AttributeSwap.slots(1,2,true,2).length==0,"Duplicate third slots are rejected");check(AttributeSwap.slots(0,2,false,3).length==0,"Out-of-range slots are rejected");
  check(Math.abs(SpacingPlan.buffer(3.1,1.5,.35)-3.625)<1e-8,"1.5 blocks per second gets a 0.525-block early-retreat buffer");
  check(SpacingPlan.buffer(3.1,-2,.35)==3.1,"A receding opponent adds no closing-speed buffer");
  check(SpacingPlan.buffer(3.1,100,.8)==5.1,"Prediction buffer is capped instead of growing without bound");
  check(SpacingPlan.buffer(Double.NaN,1,.3)==3.1,"Invalid prediction samples fall back to a finite distance");
  check(SpacingPlan.buffer(1,0,.35)==3,"Recovery distance always remains over 2.9 blocks");
  System.out.println("ALL "+checks+" COMBAT 5.27 CHECKS PASSED");
 }
}
