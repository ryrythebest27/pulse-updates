package ultrafps.pulse.ascension;
/** Side-view glider with articulated block limbs, swept wings and fading exhaust. */
public final class FlightRenderer {
 private FlightRenderer(){}
 private static void shape(GroveCanvas c,float x,float y,float scale,double angle,int color,float... xy){
  float[] xs=new float[xy.length/2],ys=new float[xs.length];double co=Math.cos(angle),si=Math.sin(angle);
  for(int i=0;i<xs.length;i++){xs[i]=x+(float)(xy[i*2]*co-xy[i*2+1]*si)*scale;ys[i]=y+(float)(xy[i*2]*si+xy[i*2+1]*co)*scale;}c.polygon(xs,ys,color);
 }
 public static void player(GroveCanvas c,ElytraFlight f,float x,float y,float s,int wing){
  double angle=f.pitch;float flutter=(float)Math.sin(f.age*8)*1.4f;
  for(int i=17;i>=0;i--){double phase=(f.age*5+i*.137)%1;float dx=(float)(18+i*(f.boost>0?5.1:3.3)+phase*7),dy=(float)(Math.sin(i*2.2+f.age*8)*(2+i*.3));int alpha=(int)((1-i/18.0)*(f.boost>0?225:100));c.fill(x-dx*s,y+dy*s,(i<4?3:2)*s,2*s,alpha<<24|(i%3==0?0xffffff:0xffb764));}
  shape(c,x,y,s,angle,GroveCanvas.shade(wing,.65),-12,-3,-31,-15-flutter,-26,2,-8,5);
  shape(c,x,y,s,angle,0xff353e78,-22,4,-6,3,-2,8,-24,11);
  shape(c,x,y,s,angle,0xff424e91,-24,0,-6,0,-3,5,-26,6);
  shape(c,x,y,s,angle,0xff253c48,-29,4,-24,4,-23,11,-30,11);
  shape(c,x,y,s,angle,0xff239f9c,-11,-6,10,-6,10,6,-10,6);
  shape(c,x,y,s,angle,0xff35b9b3,-9,-6,10,-6,10,-3,-9,-3);
  shape(c,x,y,s,angle,0xffbc8c6a,9,-10,21,-10,21,2,9,2);
  shape(c,x,y,s,angle,0xff513828,9,-11,21,-11,21,-7,9,-7);
  shape(c,x,y,s,angle,0xffebe6e0,18,-6,21,-6,21,-3,18,-3);
  shape(c,x,y,s,angle,0xff47478b,20,-6,21,-6,21,-3,20,-3);
  shape(c,x,y,s,angle,0xff26918f,0,3,8,3,14,10,8,13,-2,7);
  shape(c,x,y,s,angle,0xffd3a27c,8,9,14,7,21,12,18,16);
  shape(c,x,y,s,angle,wing,-8,-6,-28,-13-flutter,-24,6,-8,8);
  shape(c,x,y,s,angle,GroveCanvas.shade(wing,1.2),-8,-6,-28,-13-flutter,-25,-9,-8,-3);
  if(f.boost>0)shape(c,x,y,s,angle,0xffffefaa,-28,0,-40,-4,-35,1,-43,4,-28,5);
 }
 public static void landscape(GroveCanvas c,ElytraFlight f,float a,float b,float s){
  c.fill(a,b,700*s,330*s,0xffc8e7f2);
  for(int i=0;i<8;i++){float xx=(float)((i*143-f.distance*.12)%900);if(xx<0)xx+=900;float yy=30+i*29%160;c.fill(a+(xx-90)*s,b+yy*s,88*s,9*s,0xb8ffffff);c.fill(a+(xx-72)*s,b+(yy-7)*s,40*s,7*s,0xb8ffffff);}
  for(int layer=0;layer<2;layer++)for(int i=0;i<14;i++){float xx=(float)((i*81-f.distance*(layer==0?.18:.38))%1000);if(xx<0)xx+=1000;float h=40+(i*31%74),base=330-h;c.fill(a+(xx-100)*s,b+base*s,85*s,h*s,layer==0?0xff9bbfc3:0xff80aaa8);c.fill(a+(xx-100)*s,b+base*s,85*s,5*s,layer==0?0xffa6cbd0:0xff96beb0);}
 }
}
