package ultrafps.pulse.combat;
import java.util.Random;
/** A new crosshair acquisition has one reaction delay; attack cadence survives target changes. */
public final class AutoHitTiming {
    private final Random random;private int target=Integer.MIN_VALUE;private double readyAt,lastAttack=-1e9,nextInterval;
    public AutoHitTiming(long seed){random=new Random(seed);}
    public void loseTarget(){target=Integer.MIN_VALUE;}
    public void reset(){loseTarget();lastAttack=-1e9;nextInterval=0;}
    public boolean ready(int id,double now,boolean natural,double reactionMillis,double hitsPerSecond){
        if(!Double.isFinite(now))return false;
        if(target!=id){target=id;readyAt=now+(natural?Math.max(0,reactionMillis)/1000*(.8+random.nextDouble()*.4):0);}
        double interval=Math.max(1.0/Math.max(1,hitsPerSecond),nextInterval);
        return now>=readyAt&&now-lastAttack>=interval;
    }
    public void attacked(double now,boolean natural,double hitsPerSecond){lastAttack=now;nextInterval=(natural?.9+random.nextDouble()*.2:1)/Math.max(1,hitsPerSecond);}
}
