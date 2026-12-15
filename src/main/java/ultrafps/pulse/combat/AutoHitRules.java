package ultrafps.pulse.combat;
/** Auto Hit always waits for the complete weapon cooldown; timing controls can only delay it further. */
public final class AutoHitRules {
    private AutoHitRules(){}
    public static boolean full(float strength){return Float.isFinite(strength)&&strength>=1;}
    public static boolean falling(boolean grounded,double fallDistance,double velocityY,boolean restricted){
        return !grounded&&Double.isFinite(fallDistance)&&fallDistance>0&&Double.isFinite(velocityY)&&velocityY<-.001&&!restricted;
    }
}
