package ultrafps.pulse.combat;
import static ultrafps.pulse.combat.RealisticAimModel.*;
public class RealisticAimChecks {
 static int checks;static void check(boolean condition,String name){if(!condition)throw new AssertionError(name);checks++;System.out.println("PASS "+name);}
 static void near(double a,double b,String name){check(Math.abs(a-b)<1e-8,name);}
 public static void main(String[] args){
  RealisticAimModel model=new RealisticAimModel(11);model.reset(0);double[] p=model.probabilities(Situation.STILL,0);near(p[0],.25,"Initial head probability 25%");near(p[1],.5,"Initial body probability 50%");near(p[2],.25,"Initial leg probability 25%");
  model.hit(Region.HEAD,Situation.STILL,.1);p=model.probabilities(Situation.STILL,.1);near(p[0],.35,"A successful head hit adds 10 percentage points");near(p[1],.5*.65/.75,"Other probabilities decrease proportionally");
  for(int i=1;i<12;i++)model.hit(Region.HEAD,Situation.STILL,.1+i*.1);p=model.probabilities(Situation.STILL,1.2);near(p[0],.85,"Streak probability caps at 85%");
  model.hit(Region.LEGS,Situation.STILL,1.3);check(model.streak()==1,"Changing the successful region resets the old streak");near(model.probabilities(Situation.STILL,1.3)[2],.35,"New leg streak starts from its own default");
  p=model.probabilities(Situation.STILL,10);check(Math.abs(p[2]-.25)<.001,"Combo memory returns gradually to defaults");
  double[] moving=model.probabilities(new Situation(5,2,1.0,1.5,true),10);check(moving[1]>.5&&moving[2]<.25,"Knockback, elevation and strafing favor easier body tracking");
  var point=model.update(.01,Situation.STILL,10);double y=point.y(),largest=0;int switches=0;Region previous=model.region();
  for(int i=0;i<12000;i++){double now=10+i/120.0;point=model.update(1/120.0,Situation.STILL,now);largest=Math.max(largest,Math.abs(point.y()-y));y=point.y();if(model.region()!=previous){switches++;previous=model.region();}if(!Double.isFinite(point.x()+point.y()+point.z()))throw new AssertionError("Nonfinite point");}
  check(largest<.05,"Region changes have continuous bounded aim trajectories");check(switches>5&&switches<120,"Spontaneous switches are occasional rather than per-frame");
  Spring spring=new Spring();double angle=0,maxStep=0;for(int i=0;i<360;i++){double step=spring.step(90-angle,1/120.0,120);maxStep=Math.max(maxStep,Math.abs(step));angle+=step;}check(Math.abs(angle-90)<.1&&maxStep<=1.000001,"Angular spring converges without exceeding tracking speed");
  TurnYield turn=new TurnYield();turn.wrote(0,0);check(turn.observe(35,0,0,0,.02,1,60),"A deliberate jolt away yields camera control");turn.wrote(35,0);double yaw=35;for(int i=0;i<8;i++){yaw+=35;check(turn.observe(yaw,0,0,0,.02,1.02+i*.02,60),"Assistance stays released during the spin "+i);turn.wrote(yaw,0);}check(!turn.observe(360,0,0,0,.02,1.3,60),"Tracking resumes only after the full turn faces the enemy");
  turn.reset();turn.wrote(0,0);turn.observe(40,0,0,0,.02,2,60);turn.wrote(40,0);check(turn.observe(40,0,0,0,.02,4,60),"Looking away and stopping does not pull the player back");turn.wrote(40,0);turn.observe(5,0,0,0,.02,4.1,60);turn.wrote(5,0);check(!turn.observe(5,0,0,0,.02,4.5,60),"An abandoned flick resumes after returning and settling");
  AutoHitTiming timing=new AutoHitTiming(7);check(!timing.ready(1,0,true,100,8),"Natural Auto Hit has an acquisition reaction delay");check(timing.ready(1,.13,true,100,8),"Auto Hit becomes ready after that reaction delay");timing.attacked(.13,true,8);check(!timing.ready(2,.14,false,0,8),"Changing targets cannot bypass attack cadence");check(timing.ready(2,.3,false,0,8),"Attack cadence permits the next eligible hit");timing.loseTarget();check(!timing.ready(2,.31,true,100,8),"Leaving the central area restarts reaction acquisition");
  check(classify(.9)==Region.HEAD&&classify(.6)==Region.BODY&&classify(.2)==Region.LEGS,"Confirmed hit points classify the actual body region");
  System.out.println("ALL "+checks+" REALISTIC AIM CHECKS PASSED");
 }
}
