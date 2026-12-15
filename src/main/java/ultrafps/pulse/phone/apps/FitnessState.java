package ultrafps.pulse.phone.apps;
import java.time.*;import java.util.*;
public final class FitnessState {
    public static final class Day {public long steps;public double distance,seconds;}
    public long totalSteps;public double totalDistance,remainder;public int goal=5000;public TreeMap<String,Day> days=new TreeMap<>();
    public Day day(LocalDate date){String key=date.toString();Day value=days.computeIfAbsent(key,k->new Day());while(days.size()>31)days.pollFirstEntry();return value;}
    public long walk(double distance,double seconds,LocalDate date){
        if(!Double.isFinite(distance)||!Double.isFinite(seconds)||distance<0||distance>1.2||seconds<=0||seconds>.3||distance/seconds>15)return 0;
        if(distance<.003)return 0;Day d=day(date);totalDistance+=distance;d.distance+=distance;d.seconds+=seconds;remainder+=distance;long count=(long)(remainder/.75);remainder-=count*.75;totalSteps=Math.min(9_000_000_000_000L,totalSteps+count);d.steps+=count;return count;
    }
    public void validate(){if(totalSteps<0||!Double.isFinite(totalDistance)||totalDistance<0||!Double.isFinite(remainder)||remainder<0||remainder>=.75)throw new IllegalArgumentException("Invalid fitness save");goal=Math.clamp(goal,1000,50000);if(days==null)days=new TreeMap<>();if(days.size()>64)throw new IllegalArgumentException("Invalid fitness history");for(var e:days.entrySet()){LocalDate.parse(e.getKey());Day d=e.getValue();if(d==null||d.steps<0||!Double.isFinite(d.distance)||d.distance<0||!Double.isFinite(d.seconds)||d.seconds<0)throw new IllegalArgumentException("Invalid fitness day");}}
}
