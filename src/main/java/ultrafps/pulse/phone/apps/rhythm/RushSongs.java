package ultrafps.pulse.phone.apps.rhythm;
import java.util.*;
/** Original little compositions; no copyrighted audio is bundled or fetched. */
public final class RushSongs {
 public record Song(String id,String title,String mood,int bpm,int bars,int root,boolean minor,int color,int[] progression,int[] melody) {public double duration(){return bars*240.0/bpm+3;}}
 public static final LinkedHashMap<String,Song> ALL=new LinkedHashMap<>();
 static{
  add(new Song("lantern","Lantern Circuit","Warm keys · mellow groove",104,24,60,false,0xeeb96c,new int[]{0,4,5,3},new int[]{0,2,4,2,7,4,2,1,0,2,4,7,9,7,4,2}));
  add(new Song("copper","Copper Coast","Bright plucks · coastal beat",118,24,62,false,0xd99473,new int[]{0,5,3,4},new int[]{4,2,0,2,4,7,4,2,5,4,2,0,2,4,7,9}));
  add(new Song("amethyst","Amethyst Skies","Soft bells · midnight bass",96,24,57,true,0xb39cdd,new int[]{0,5,2,6},new int[]{0,2,4,7,4,2,1,0,2,4,6,4,2,1,0,-1}));
  add(new Song("sunrise","Overworld Sunrise","Shimmering arps · moving drums",128,32,64,false,0x80c4b1,new int[]{0,3,5,4},new int[]{0,4,2,7,4,9,7,4,2,5,4,9,7,4,2,1}));
 }
 private static void add(Song s){ALL.put(s.id,s);}private RushSongs(){}
 public static Song get(String id){Song s=ALL.get(id);if(s==null)throw new IllegalArgumentException("Unknown original song");return s;}
 public static int scale(int degree,boolean minor){int[] scale=minor?new int[]{0,2,3,5,7,8,10}:new int[]{0,2,4,5,7,9,11};return 12*Math.floorDiv(degree,7)+scale[Math.floorMod(degree,7)];}
}
