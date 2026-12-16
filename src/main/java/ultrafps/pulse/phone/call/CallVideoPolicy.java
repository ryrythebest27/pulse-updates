package ultrafps.pulse.phone.call;
/** Small video frames and one in-flight copy; terrain stays a separate persistent scene. */
public final class CallVideoPolicy {
    public static final int TERRAIN_RADIUS=3,MAX_HEIGHT=640;
    private CallVideoPolicy(){}
    public static int height(int requested){return Math.clamp(requested,216,MAX_HEIGHT);}
    public static int width(int height){return Math.max(2,((int)Math.round(height*280.0/597.0))&~1);}
    public static long interval(boolean direct,boolean group,double renderMs){long base=group?125:direct?66:83;return Math.max(base,Math.min(333,(long)Math.ceil(Math.max(0,renderMs)*3)));}
}
