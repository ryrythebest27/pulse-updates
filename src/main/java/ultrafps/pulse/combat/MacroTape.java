package ultrafps.pulse.combat;
import java.util.*;

/** Local Minecraft input data only; no scripts or operating-system input injection. */
public record MacroTape(int version,int width,int height,int guiScale,float yaw,float pitch,int slot,long duration,List<Event> events) {
    public static final int MAX_EVENTS=60000;
    public MacroTape { events=List.copyOf(events); }
    public record Event(long ms,String kind,String screen,int action,int code,int keycode,int modifiers,double x,double y,double dx,double dy,String text){}
    public void validate(){
        if(version!=1||width<1||height<1||guiScale<1||slot<0||slot>8||duration<0||duration>300_000||events.size()>MAX_EVENTS||!Float.isFinite(yaw)||!Float.isFinite(pitch))throw new IllegalArgumentException("Invalid macro header");
        long previous=0;
        for(Event e:events){
            if(e==null||e.ms<previous||e.ms>duration||e.screen==null||e.screen.length()>256||e.text!=null&&e.text.length()>16384||e.action< -1||e.action>1||e.modifiers<0||e.modifiers>65535||e.kind==null||!Set.of("key","char","button","move","scroll","wait").contains(e.kind))throw new IllegalArgumentException("Invalid macro event");
            if(e.kind.equals("wait")&&(e.dx<0||e.ms+e.dx>duration))throw new IllegalArgumentException("Wait exceeds recording duration");
            if(!Double.isFinite(e.x)||!Double.isFinite(e.y)||!Double.isFinite(e.dx)||!Double.isFinite(e.dy)||Math.abs(e.x)>4||Math.abs(e.y)>4||Math.abs(e.dx)>1_000_000||Math.abs(e.dy)>1_000_000)throw new IllegalArgumentException("Invalid mouse coordinates");
            if(e.kind.equals("key")&&(e.code<0||e.code>511)||e.kind.equals("button")&&(e.code<1||e.code>8)||e.kind.equals("char")&&!Character.isValidCodePoint(e.code))throw new IllegalArgumentException("Invalid input code");
            previous=e.ms;
        }
    }
}
