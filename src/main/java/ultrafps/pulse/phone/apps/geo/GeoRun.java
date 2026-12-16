package ultrafps.pulse.phone.apps.geo;
import java.util.*;
public final class GeoRun {
 public static final class Guess {public double x,z,distance;public int score;public Guess(){}Guess(double x,double z,GeoWorld.Spot actual){this.x=x;this.z=z;distance=Math.hypot(x-actual.x(),z-actual.z());score=points(distance);}}
 public String id,dailyKey="",duelId="",phase="scene";public long seed;public int round;public double yaw,pitch=4,guessX,guessZ,mapX,mapZ,zoom=1;public boolean marker;public ArrayList<Guess> guesses=new ArrayList<>();
 public GeoRun(){}public GeoRun(long seed,String daily){this.id=UUID.randomUUID().toString();this.seed=seed;dailyKey=daily;yaw=new GeoWorld(seed).spots().getFirst().yaw();}
 public GeoWorld.Spot target(){return new GeoWorld(seed).spots().get(Math.min(4,round));}
 public int total(){int n=0;for(Guess g:guesses)n+=g.score;return n;}
 public boolean mark(double x,double z){if(round>=5||phase.equals("reveal")||!valid(x,z))return false;guessX=x;guessZ=z;marker=true;return true;}
 public boolean submit(){if(!marker||round>=5||guesses.size()!=round)return false;guesses.add(new Guess(guessX,guessZ,target()));phase="reveal";return true;}
 public boolean next(){if(!phase.equals("reveal"))return false;round++;marker=false;zoom=1;mapX=mapZ=0;if(round==5)phase="complete";else{yaw=target().yaw();pitch=4;phase="scene";}return true;}
 public static boolean valid(double x,double z){return Double.isFinite(x)&&Double.isFinite(z)&&Math.abs(x)<=GeoWorld.EXTENT&&Math.abs(z)<=GeoWorld.EXTENT;}
 public static int points(double distance){if(!Double.isFinite(distance)||distance<0)throw new IllegalArgumentException("Invalid guess distance");return (int)Math.round(5000*Math.exp(-Math.max(0,distance-20)/850));}
 public static double scale(double zoom,double width){if(!Double.isFinite(zoom)||zoom<1||zoom>16||!Double.isFinite(width)||width<=0)throw new IllegalArgumentException("Invalid map scale");return GeoWorld.EXTENT*2/(width*zoom);}
 public void pan(double dx,double dz){if(!Double.isFinite(dx)||!Double.isFinite(dz))return;mapX=Math.clamp(mapX+dx,-GeoWorld.EXTENT,GeoWorld.EXTENT);mapZ=Math.clamp(mapZ+dz,-GeoWorld.EXTENT,GeoWorld.EXTENT);}
 public void validate(){if(!GeoState.uuid(id)||dailyKey==null||!dailyKey.isEmpty()&&!GeoState.date(dailyKey)||duelId==null||!duelId.isEmpty()&&!GeoState.uuid(duelId)||phase==null||!Set.of("scene","map","reveal","complete").contains(phase)||round<0||round>5||!Double.isFinite(yaw)||yaw<0||yaw>=360||!Double.isFinite(pitch)||pitch< -35||pitch>35||!valid(guessX,guessZ)||!valid(mapX,mapZ)||!Double.isFinite(zoom)||zoom<1||zoom>16||guesses==null||guesses.size()>5||guesses.size()!=(phase.equals("reveal")?round+1:round)||phase.equals("complete")&&round!=5)throw new IllegalArgumentException("Invalid location run");var spots=new GeoWorld(seed).spots();for(int i=0;i<guesses.size();i++){Guess g=guesses.get(i);if(g==null||!valid(g.x,g.z)||!Double.isFinite(g.distance)||Math.abs(g.distance-Math.hypot(g.x-spots.get(i).x(),g.z-spots.get(i).z()))>.001||g.score!=points(g.distance))throw new IllegalArgumentException("Invalid location score");}}
}
