package ultrafps.pulse.phone.apps.rhythm;
import java.util.*;
/** Note timing is shared by the melody rhythm and chart; seeded lane patterns repeat musically. */
public final class RushChart {
 public record Note(int lane,int ms){}
 public static ArrayList<Note> original(String id,int difficulty,long seed){var s=RushSongs.get(id);return create(s.bpm(),s.bars()*4,difficulty,seed,1000);}
 public static ArrayList<Note> practice(int bpm,int seconds,int difficulty,long seed){return create(bpm,Math.max(4,(int)((seconds-2)*bpm/60.0)),difficulty,seed,1000);}
 private static ArrayList<Note> create(int bpm,int beats,int difficulty,long seed,int offset){
  if(bpm<60||bpm>220||beats<4||beats>1200||difficulty<0||difficulty>2)throw new IllegalArgumentException("Invalid chart");Random r=new Random(seed);ArrayList<Note> out=new ArrayList<>();int[] motif={0,1,2,3,2,1,3,0,1,3,2,0,2,3,1,0};int shift=r.nextInt(4);
  for(int beat=0;beat<beats;beat++){
   if(difficulty==0&&beat%4==3)continue;int lane=(motif[beat%motif.length]+shift+(beat/16)%2)%4;int ms=offset+(int)Math.round(beat*60000.0/bpm);out.add(new Note(lane,ms));
   if(difficulty>=1&&beat%4==2||difficulty==2&&beat%4!=3)out.add(new Note((lane+1+(beat%2))%4,offset+(int)Math.round((beat+.5)*60000.0/bpm)));
   if(difficulty==2&&beat%8==7)out.add(new Note((lane+2)%4,ms));
  }out.sort(Comparator.comparingInt(Note::ms).thenComparingInt(Note::lane));if(out.size()>3000)throw new IllegalArgumentException("Chart too long");return out;
 }
 public static String hash(List<Note> notes){try{var d=java.security.MessageDigest.getInstance("SHA-256");for(Note n:notes)d.update(java.nio.ByteBuffer.allocate(8).putInt(n.lane).putInt(n.ms).array());return HexFormat.of().formatHex(d.digest());}catch(Exception e){throw new AssertionError(e);}}
 private RushChart(){}
}
