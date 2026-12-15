package ultrafps.pulse.combat;
/** Velocities are blocks/second; the look-ahead is seconds. No position is teleported. */
public final class SpacingPlan {
    private SpacingPlan(){}
    public static double buffer(double distance,double closingSpeed,double lookAhead){
        if(!Double.isFinite(distance)||!Double.isFinite(closingSpeed)||!Double.isFinite(lookAhead))return 3.1;
        return Math.max(3,distance)+Math.min(2,Math.max(0,closingSpeed)*Math.max(0,Math.min(.8,lookAhead)));
    }
    public static double smooth(double old,double sample){return old+(Math.max(-12,Math.min(12,sample))-old)*.24;}
}
