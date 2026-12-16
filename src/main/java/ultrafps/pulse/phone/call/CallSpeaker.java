package ultrafps.pulse.phone.call;
import java.util.*;
/** Reads already-received levels only; hysteresis avoids a flickering voice border. */
public final class CallSpeaker {
    private final HashMap<Integer,Double> smooth=new HashMap<>();private long last,heldUntil;private int speaker=Integer.MIN_VALUE;
    public int update(Map<Integer,Float> levels,long now){double dt=last==0?.05:Math.clamp((now-last)/1000.,0,.25);last=now;smooth.keySet().retainAll(levels.keySet());double strongest=.075;int choice=Integer.MIN_VALUE;for(var e:levels.entrySet()){double raw=Float.isFinite(e.getValue())?Math.clamp(e.getValue(),0,1):0,old=smooth.getOrDefault(e.getKey(),0.0),alpha=1-Math.exp(-dt/(raw>old?.065:.22)),value=old+(raw-old)*alpha;smooth.put(e.getKey(),value);if(value>strongest){strongest=value;choice=e.getKey();}}
        if(choice!=Integer.MIN_VALUE&&(choice==speaker||now>=heldUntil||strongest>smooth.getOrDefault(speaker,0.0)*1.6)){speaker=choice;heldUntil=now+220;}else if(choice==Integer.MIN_VALUE&&now>=heldUntil)speaker=Integer.MIN_VALUE;if(!levels.containsKey(speaker))speaker=Integer.MIN_VALUE;return speaker;}
    public void clear(){smooth.clear();last=heldUntil=0;speaker=Integer.MIN_VALUE;}
}
