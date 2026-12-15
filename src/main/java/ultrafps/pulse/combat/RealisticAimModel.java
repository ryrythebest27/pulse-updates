package ultrafps.pulse.combat;

import java.util.Random;

/** Time-based, testable tracking state. Random choices are made at gesture boundaries, never every frame. */
public final class RealisticAimModel {
    public enum Region { HEAD, BODY, LEGS }
    public record Situation(double distance, double elevation, double verticalSpeed, double strafeSpeed, boolean airborne) {
        public static final Situation STILL = new Situation(3, 0, 0, 0, false);
    }
    public record Point(double x, double y, double z) {}
    private static final double[] BASE = {.25, .50, .25};
    private final Random random;
    private Region chosen, lastRegion;
    private int streak;
    private double lastHit = -1e9, nextChoice, nextDrift, switchAt;
    private double x=.5, y=.60, z=.5, vx, vy, vz, gx=.5, gy=.60, gz=.5, overshoot;

    public RealisticAimModel(long seed) { random = new Random(seed); }
    public Region region() { return chosen; }
    public int streak() { return streak; }
    public void reset(double now) {
        lastRegion=null; streak=0; lastHit=-1e9; x=z=.5; y=.60; vx=vy=vz=0;
        chosen=null; choose(Situation.STILL,now,false); nextChoice=now+1.2;
    }
    private double memory(double now) { return Math.exp(-Math.max(0,now-lastHit-1.6)/1.1); }
    public double[] probabilities(Situation situation,double now) {
        double[] weights=BASE.clone();
        if(lastRegion!=null&&streak>0) {
            int hit=lastRegion.ordinal(); double boosted=Math.min(.85,BASE[hit]+.10*streak);
            weights[hit]=BASE[hit]+(boosted-BASE[hit])*memory(now);
            for(int i=0;i<3;i++)if(i!=hit)weights[i]=BASE[i]*(1-weights[hit])/(1-BASE[hit]);
        }
        double vertical=Math.min(2,Math.abs(situation.verticalSpeed())),strafe=Math.min(2,Math.abs(situation.strafeSpeed()));
        double strength=lastRegion!=null&&now-lastHit<1.6?.30:1;
        weights[0]*=Math.pow(1/(1+.35*vertical+.20*strafe+.05*Math.max(0,situation.distance()-3)),strength);
        weights[1]*=Math.pow(1+.20*vertical+.12*strafe+.05*Math.max(0,situation.distance()-3),strength);
        weights[2]*=Math.pow(1/(1+(situation.airborne()?.55:0)+.18*Math.abs(situation.elevation())+.16*strafe),strength);
        double sum=weights[0]+weights[1]+weights[2]; for(int i=0;i<3;i++)weights[i]/=sum;
        for(int i=0;i<3;i++)if(weights[i]>.85){double rest=1-weights[i];for(int j=0;j<3;j++)if(j!=i)weights[j]*=.15/rest;weights[i]=.85;break;}
        return weights;
    }
    public void hit(Region actual,Situation situation,double now) {
        streak=actual==lastRegion&&now-lastHit<=1.6?Math.min(20,streak+1):1;
        lastRegion=actual; lastHit=now; choose(situation,now,random.nextDouble()<.05);
        nextChoice=now+between(.9,1.6);
    }
    private void choose(Situation situation,double now,boolean different) {
        double[] p=probabilities(situation,now);
        if(different&&chosen!=null){p[chosen.ordinal()]=0;double sum=p[0]+p[1]+p[2];for(int i=0;i<3;i++)p[i]/=sum;}
        double roll=random.nextDouble();Region next=roll<p[0]?Region.HEAD:roll<p[0]+p[1]?Region.BODY:Region.LEGS;
        if(next!=chosen){chosen=next;switchAt=now;overshoot=random.nextDouble()<.27?between(-.045,.055):0;}
        drift(now);
    }
    public void preferBody(double now) { if(chosen!=Region.BODY){chosen=Region.BODY;switchAt=now;overshoot=0;drift(now);} }
    private void drift(double now) {
        gx=.5+clamp(random.nextGaussian()*.09,-.23,.23);gz=.5+clamp(random.nextGaussian()*.08,-.20,.20);
        gy=switch(chosen){case HEAD->between(.82,.91);case BODY->between(.51,.70);case LEGS->between(.17,.34);};
        nextDrift=now+between(.45,.95);
    }
    public Point update(double elapsed,Situation situation,double now) {
        if(chosen==null)reset(now);double dt=clamp(elapsed,0,.05);
        if(now>=nextChoice){boolean difficult=Math.abs(situation.verticalSpeed())>.38||situation.strafeSpeed()>.7;
            if(now-lastHit>1.6||random.nextDouble()<(difficult?.23:.045))choose(situation,now,true);
            nextChoice=now+between(.9,1.6);
        }
        if(now>=nextDrift)drift(now);
        double targetY=gy+overshoot*Math.exp(-Math.max(0,now-switchAt)*7);
        // Correlated spring motion: the previous velocity carries into the next sample.
        double omega=11,damping=1.72*omega;
        vx+=(omega*omega*(gx-x)-damping*vx)*dt;vy+=(omega*omega*(targetY-y)-damping*vy)*dt;vz+=(omega*omega*(gz-z)-damping*vz)*dt;
        x=clamp(x+vx*dt,.12,.88);y=clamp(y+vy*dt,.10,.94);z=clamp(z+vz*dt,.12,.88);
        return new Point(x,y,z);
    }
    private double between(double min,double max){return min+random.nextDouble()*(max-min);}
    public static Region classify(double heightFraction){return heightFraction>=.78?Region.HEAD:heightFraction<.42?Region.LEGS:Region.BODY;}
    public static double clamp(double v,double lo,double hi){return Math.max(lo,Math.min(hi,v));}
    public static double wrap(double angle){angle%=360;if(angle>=180)angle-=360;if(angle< -180)angle+=360;return angle;}

    public static final class Spring {
        private double velocity;
        public void reset(){velocity=0;}
        public double step(double error,double dt,double speed){
            if(!Double.isFinite(error)||!Double.isFinite(dt)||dt<=0){reset();return 0;}
            if(!Double.isFinite(speed)||speed<=0)speed=120;
            dt=Math.min(.05,dt);double acceleration=clamp(144*error-21*velocity,-speed*7,speed*7);
            velocity=clamp(velocity+acceleration*dt,-speed,speed);
            if(Math.abs(error)<.025&&Math.abs(velocity)<.3){velocity=0;return 0;}
            return velocity*dt;
        }
    }
    /** Observes only changes since our last output, so assistance cannot mistake itself for mouse input. */
    public static final class TurnYield {
        private boolean ready,active;
        private double writtenYaw,writtenPitch,lastMotion,progress,direction,manual;
        public void reset(){ready=active=false;manual=progress=direction=0;}
        public boolean active(){return active;}
        public double manual(){return manual;}
        public void wrote(double yaw,double pitch){writtenYaw=yaw;writtenPitch=pitch;ready=true;}
        public boolean observe(double yaw,double pitch,double desiredYaw,double desiredPitch,double dt,double now,double cone){
            if(!ready||dt<=0){wrote(yaw,pitch);return active;}
            double dx=yaw-writtenYaw,dy=pitch-writtenPitch;manual=Math.hypot(dx,dy);
            double error=Math.abs(wrap(desiredYaw-yaw)),oldError=Math.abs(wrap(desiredYaw-writtenYaw));
            boolean away=error>oldError+.15&&error>12;
            if(!active&&((Math.abs(dx)>.65&&Math.abs(dx)/dt>260&&(away||Math.abs(dx)>30))
                ||Math.abs(dy)>10&&Math.abs(dy)/dt>240&&Math.abs(desiredPitch-pitch)>25)){
                active=true;progress=0;direction=Math.signum(dx);lastMotion=now;
            }
            if(active){if(manual>.25)lastMotion=now;if(direction==0&&Math.abs(dx)>1)direction=Math.signum(dx);progress+=dx*direction;
                boolean facing=error<=clamp(cone/2,12,28)&&Math.abs(desiredPitch-pitch)<42;
                if(facing&&(progress>=350||now-lastMotion>.30))active=false;
            }
            return active;
        }
    }
}
