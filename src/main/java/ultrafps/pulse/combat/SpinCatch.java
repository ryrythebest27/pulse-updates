package ultrafps.pulse.combat;
import static ultrafps.pulse.combat.RealisticAimModel.*;
/** Brakes real mouse input near the return of a manual full turn. It never generates the spin. */
public final class SpinCatch {
    public record Motion(double yaw,double pitch){}
    private boolean turning;private double direction,progress,lastMotion,catchUntil;
    public void reset(){turning=false;progress=direction=catchUntil=0;}
    public boolean turning(double now){return turning;}
    public boolean catching(double now){return now<catchUntil;}
    public Motion filter(double yaw,double pitch,double desiredYaw,double desiredPitch,double dx,double dy,double dt,double now,double window,double strength){
        if(!Double.isFinite(dx+dy+dt)||dt<=0)return new Motion(0,0);strength=clamp(strength,0,1);window=clamp(window,15,90);
        boolean away=Math.abs(wrap(desiredYaw-yaw-dx))>Math.abs(wrap(desiredYaw-yaw))+.15&&Math.abs(wrap(desiredYaw-yaw-dx))>12;
        if(!turning&&!catching(now)&&Math.abs(dx)>.65&&Math.abs(dx)/dt>240&&(away||Math.abs(dx)>30)){turning=true;direction=Math.signum(dx);progress=0;}
        if(turning){
            if(Math.abs(dx)>.05)lastMotion=now;
            if(dx*direction< -2){reset();return new Motion(dx,dy);}
            double ahead=direction*wrap(desiredYaw-yaw);
            if(progress>=270&&ahead>=0&&ahead<=window){
                double factor=1-strength*(1-Math.pow(ahead/window,2));double applied=dx*factor;
                if(dx*direction>0&&dx*direction>ahead&&strength>=.5)applied=direction*Math.min(Math.abs(applied),ahead+.25);
                dx=applied;dy*=1-strength*.45;
                if(ahead-dx*direction<=2.5&&ahead-dx*direction>=-1){turning=false;catchUntil=now+.38;}
            }
            progress+=dx*direction;
            if(progress>430){reset();}
        }else if(catching(now)){
            // A strong continued turn or reversal is an explicit choice to keep moving.
            if(Math.abs(dx)>65||dx*direction< -8){reset();return new Motion(dx,dy);}
            double error=wrap(desiredYaw-yaw),scaled=dx*(1-strength*.88);
            if(dx*error>0&&Math.abs(scaled)>Math.abs(error))scaled=error;
            if(dx*error<=0){double allowed=1+(1-strength)*2;scaled=Math.copySign(Math.min(Math.abs(scaled),Math.max(0,allowed-Math.abs(error))),dx);}
            dx=scaled;dy*=1-strength*.35;
        }
        return new Motion(dx,dy);
    }
}
