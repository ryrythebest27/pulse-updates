package ultrafps.pulse.phone.apps.geo;
import java.util.*;
/** An independent deterministic toy world. Never reads a Minecraft world, player or network. */
public final class GeoWorld {
 public static final int EXTENT=4096,WATER=25;
 public record Biome(String id,String name,int ground,int foliage){}
 public record Landmark(int id,String name,String kind,double x,double z,int biome){}
 public record Spot(double x,double z,double yaw,int landmark){}
 public static final Biome[] BIOMES={new Biome("meadow","Sunfield Meadow",0x9bbd78,0x66975e),new Biome("forest","Pinewatch Forest",0x789f6c,0x416c57),new Biome("desert","Dune Crown",0xd8c38b,0x90a67d),new Biome("snow","Frostspire",0xcbd9d4,0x75918a),new Biome("mesa","Ember Mesa",0xc58e6d,0x85775d),new Biome("coast","Azure Coast",0xbfcba0,0x7eaa82),new Biome("marsh","Fern Vale",0x7caa96,0x537d68),new Biome("ridge","Crystal Ridge",0xa7a9be,0x8293aa),new Biome("grove","Blossom Grove",0xa5be89,0xdba6b8)};
 private static final String[] KINDS={"windmill","watchtower","temple","tower","arch","lighthouse","mushroom","crystal","pagoda"};
 public final long seed;public final List<Landmark> landmarks;private final double riverPhase;
 public GeoWorld(long seed){this.seed=seed;Random r=new Random(seed^0x4f6a76a2L);ArrayList<Integer> kinds=new ArrayList<>();for(int i=0;i<9;i++)kinds.add(i);Collections.shuffle(kinds,r);ArrayList<Landmark> list=new ArrayList<>();for(int row=0;row<3;row++)for(int col=0;col<3;col++){int id=row*3+col,biome=kinds.get(id);double x=(col-1)*2350+r.nextInt(600)-300,z=(row-1)*2350+r.nextInt(600)-300;list.add(new Landmark(id,BIOMES[biome].name(),KINDS[biome],x,z,biome));}landmarks=List.copyOf(list);riverPhase=r.nextDouble()*6.28;}
 public static long hash(long seed,int x,int z){long n=seed+x*0x632be59bd9b4e019L+z*0x9e3779b97f4a7c15L;n=(n^(n>>>30))*0xbf58476d1ce4e5b9L;n=(n^(n>>>27))*0x94d049bb133111ebL;return n^(n>>>31);}
 private double noise(double x,double z,double scale){double a=x/scale,b=z/scale;int ix=(int)Math.floor(a),iz=(int)Math.floor(b);double u=a-ix,v=b-iz;u=u*u*(3-2*u);v=v*v*(3-2*v);double aa=unit(ix,iz),ab=unit(ix+1,iz),ba=unit(ix,iz+1),bb=unit(ix+1,iz+1);return (aa*(1-u)+ab*u)*(1-v)+(ba*(1-u)+bb*u)*v;}
 private double unit(int x,int z){return (hash(seed,x,z)>>>11)*0x1.0p-53;}
 public Landmark nearest(double x,double z){Landmark closest=null;double best=Double.POSITIVE_INFINITY;for(Landmark l:landmarks){double d=Math.hypot(x-l.x,z-l.z);if(d<best){best=d;closest=l;}}return closest;}
 public int biome(double x,double z){return nearest(x,z).biome;}
 public double river(double x){return Math.sin(x/730+riverPhase)*370+Math.sin(x/1700-riverPhase)*430;}
 public double height(double x,double z){Landmark l=nearest(x,z);double d=Math.hypot(x-l.x,z-l.z);double h=37+(noise(x,z,750)-.5)*25+(noise(x,z,180)-.5)*9;
  if(l.biome==7)h+=Math.max(0,1-d/1400)*110;if(l.biome==3)h+=Math.max(0,1-d/1500)*55;if(l.biome==4)h=Math.rint(h/12)*12+6;
  double ocean=Math.max(Math.abs(x),Math.abs(z));if(ocean>3450)h-=(ocean-3450)*.07;
  if(Math.abs(z-river(x))<65)h=WATER-5;
  if(l.biome==5&&Math.hypot(x-(l.x-410),z-(l.z+120))<410)h=WATER-7;
  if(d<100)h=Math.max(h,46*(1-d/160)+20);return Math.rint(h/4)*4;
 }
 public boolean water(double x,double z){return height(x,z)<WATER;}
 public double roadDistance(double x,double z){double best=Double.POSITIVE_INFINITY;for(int i=0;i<9;i++)for(int delta:new int[]{1,3}){int j=i+delta;if(j>=9||delta==1&&i/3!=j/3)continue;var a=landmarks.get(i);var b=landmarks.get(j);double vx=b.x-a.x,vz=b.z-a.z,t=Math.clamp(((x-a.x)*vx+(z-a.z)*vz)/(vx*vx+vz*vz),0,1);best=Math.min(best,Math.hypot(x-a.x-vx*t,z-a.z-vz*t));}return best;}
 public int color(double x,double z){if(water(x,z))return 0x72afc6;int base=BIOMES[biome(x,z)].ground;if(roadDistance(x,z)<13)return 0xc8ad85;return base;}
 public double surface(double x,double z){return Math.max(WATER,height(x,z));}
 public List<Spot> spots(){Random r=new Random(seed^0x5b8b6d92L);ArrayList<Integer> order=new ArrayList<>();for(int i=0;i<9;i++)order.add(i);Collections.shuffle(order,r);ArrayList<Spot> spots=new ArrayList<>();for(int n=0;n<5;n++){Landmark l=landmarks.get(order.get(n));double x=l.x,z=l.z;for(int tries=0;tries<100;tries++){double angle=r.nextDouble()*Math.PI*2,d=135+r.nextInt(210);double xx=l.x+Math.sin(angle)*d,zz=l.z+Math.cos(angle)*d;if(!water(xx,zz)&&height(xx,zz)<lTerrainMax(l)){x=xx;z=zz;break;}}double yaw=Math.toDegrees(Math.atan2(l.x-x,z-l.z))+(r.nextDouble()-.5)*28;spots.add(new Spot(x,z,wrap(yaw),l.id));}return List.copyOf(spots);}
 private double lTerrainMax(Landmark l){return height(l.x,l.z)+55;}
 public boolean visible(double x,double y,double z,double tx,double ty,double tz){for(int i=1;i<30;i++){double t=i/30.0;if(surface(x+(tx-x)*t,z+(tz-z)*t)>y+(ty-y)*t-2)return false;}return true;}
 public static double wrap(double degrees){return (degrees%360+360)%360;}
}
