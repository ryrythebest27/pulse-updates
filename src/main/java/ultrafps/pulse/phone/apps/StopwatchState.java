package ultrafps.pulse.phone.apps;
import java.util.*;
public final class StopwatchState {
    public long elapsedMillis,startedAt;public boolean running;public ArrayList<Long> laps=new ArrayList<>();
    public long elapsed(long now){long delta=running?Math.max(0,Math.min(315360000000L,now-startedAt)):0;return Math.max(laps==null||laps.isEmpty()?0:laps.getLast(),Math.min(315360000000L,Math.max(0,elapsedMillis)+delta));}
    public void start(long now){if(!running){startedAt=now;running=true;}}
    public void pause(long now){if(running){elapsedMillis=elapsed(now);running=false;startedAt=0;}}
    public void reset(){elapsedMillis=startedAt=0;running=false;laps.clear();}
    public boolean lap(long now){if(!running||laps.size()>=250)return false;laps.add(elapsed(now));return true;}
    public long lapDuration(int index){return laps.get(index)-(index==0?0:laps.get(index-1));}
    public void validate(){elapsedMillis=Math.max(0,Math.min(315360000000L,elapsedMillis));if(startedAt<0)running=false;if(laps==null)laps=new ArrayList<>();long previous=0;for(long lap:laps){if(lap<previous||lap>315360000000L)throw new IllegalArgumentException("Invalid stopwatch laps");previous=lap;}if(laps.size()>250)throw new IllegalArgumentException("Too many laps");}
}
