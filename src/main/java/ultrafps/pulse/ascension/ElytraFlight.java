package ultrafps.pulse.ascension;
import java.util.*;
/** Fixed-step gliding with drag, short firework thrust, and continuous acceleration. */
public final class ElytraFlight {
 public static final double WIDTH=700,HEIGHT=330;
 public double y=165,velocity,age,spawn,speed=155,distance,pitch,boost;
 public int score;public boolean playing,dead;public final List<Pipe> pipes=new ArrayList<>();
 private final Random random;private double accumulator,spawnDistance;
 public ElytraFlight(){this(new Random());}public ElytraFlight(Random random){this.random=random;}
 public static final class Pipe {public double x,gap;public boolean passed;Pipe(double x,double gap){this.x=x;this.gap=gap;}}
 public void start(){y=165;velocity=0;age=0;score=0;speed=155;distance=pitch=boost=0;playing=true;dead=false;pipes.clear();accumulator=0;spawnDistance=100;}
 public void flap(){if(!playing)start();velocity=Math.max(-245,velocity-105);boost=.18;}
 public double gapSize(){return Math.max(108,150-score*.34);}
 public double targetSpeed(){return Math.min(410,155+score*2.3+Math.min(55,age*.45));}
 public void update(double dt){if(!playing||!Double.isFinite(dt))return;accumulator+=Math.min(.1,Math.max(0,dt));while(accumulator>=1.0/120){step(1.0/120);accumulator-=1.0/120;if(!playing)break;}}
 private void step(double dt){
  age+=dt;speed+=(targetSpeed()-speed)*Math.min(1,dt*1.8);double travel=speed*dt;distance+=travel;
  double thrust=boost>0?670:0;boost=Math.max(0,boost-dt);velocity=Math.clamp(velocity+(320-thrust-.85*velocity)*dt,-265,300);y+=velocity*dt;
  pitch+=(Math.clamp(Math.atan2(velocity,speed)*.65,-.65,.75)-pitch)*Math.min(1,dt*9);
  spawnDistance-=travel;if(spawnDistance<=0){double half=gapSize()/2,margin=half+22;pipes.add(new Pipe(WIDTH+30,margin+random.nextDouble()*(HEIGHT-2*margin)));spawnDistance+=245+Math.min(55,score*.4);}
  for(Pipe p:pipes){p.x-=travel;if(!p.passed&&p.x+45<96){p.passed=true;score++;}if(p.x<128&&p.x+45>96&&(y-9<p.gap-gapSize()/2||y+9>p.gap+gapSize()/2))die();}
  pipes.removeIf(p->p.x< -55);if(y<10||y>HEIGHT-10)die();
 }
 private void die(){playing=false;dead=true;boost=0;}
}
