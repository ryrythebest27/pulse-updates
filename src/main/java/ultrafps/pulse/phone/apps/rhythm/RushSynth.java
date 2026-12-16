package ultrafps.pulse.phone.apps.rhythm;
import java.util.*;
import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;
/** Layered original chiptune/pop sketches: lead, pad chords, bass and synthesized drums. */
public final class RushSynth {
 public static final int RATE=44100;
 public static byte[] render(String id){return render(id,RushSongs.get(id).duration());}
 public static byte[] render(String id,double seconds){return render(id,seconds,()->true);}
 static byte[] render(String id,double seconds,BooleanSupplier active){
  check(active);var s=RushSongs.get(id);if(!Double.isFinite(seconds))throw new IllegalArgumentException("Invalid song duration");int length=(int)Math.ceil(Math.min(s.duration(),Math.max(1,seconds))*RATE);float[] left=new float[length],right=new float[length];double beat=60.0/s.bpm();
  for(int bar=0;bar<s.bars();bar++){
   check(active);
   double at=1+bar*beat*4;int degree=s.progression()[bar%s.progression().length];int root=s.root()+RushSongs.scale(degree,s.minor());
   for(int n:new int[]{0,2,4})voice(left,right,at,beat*3.9,s.root()+RushSongs.scale(degree+n,s.minor()),.075,0,n==0?-.35:n==2?.35:0,active);
   for(int step=0;step<8;step++){
    int motif=s.melody()[(bar*8+step)%s.melody().length];int note=s.root()+12+RushSongs.scale(motif,s.minor());if(bar%8>=4)note+=step%4==3?12:0;
    if(!(bar%8==7&&step>=6))voice(left,right,at+step*.5*beat,beat*.4,note,.19,s.id().equals("amethyst")?2:1,Math.sin(step)*.3,active);
   }
   for(int b=0;b<4;b++){
    voice(left,right,at+b*beat,beat*.74,root-24+(b==2?7:0),.21,3,0,active);
    drum(left,right,at+b*beat,0,.31,bar*31+b,active);if(b==1||b==3)drum(left,right,at+b*beat,1,.18,bar*17+b,active);
    drum(left,right,at+b*beat,2,.07,bar*19+b,active);drum(left,right,at+(b+.5)*beat,2,.045,bar*23+b,active);
   }
   if(bar%8==7)for(int j=0;j<4;j++)drum(left,right,at+(3+j*.25)*beat,1,.08+j*.02,bar*37+j,active);
  }
  check(active);byte[] pcm=new byte[length*4];for(int i=0;i<length;i++){if((i&2047)==0)check(active);double fade=Math.min(1,Math.max(0,(length-i)/(RATE*.8)));int a=(int)(Math.tanh(left[i]*1.1)*24500*fade),b=(int)(Math.tanh(right[i]*1.1)*24500*fade);pcm[i*4]=(byte)a;pcm[i*4+1]=(byte)(a>>8);pcm[i*4+2]=(byte)b;pcm[i*4+3]=(byte)(b>>8);}return pcm;
 }
 private static void check(BooleanSupplier active){if(Thread.currentThread().isInterrupted()||!active.getAsBoolean())throw new CancellationException("Song playback was cancelled");}
 private static void voice(float[] left,float[] right,double at,double duration,int midi,double gain,int kind,double pan,BooleanSupplier active){
  int start=(int)(at*RATE),count=(int)(duration*RATE);double hz=440*Math.pow(2,(midi-69)/12.0);
  for(int i=0;i<count&&start+i<left.length;i++)if(start+i>=0){if((i&2047)==0)check(active);double t=i/(double)RATE,phase=t*hz*2*Math.PI,env=Math.min(1,t/.012)*Math.min(1,(duration-t)/.08);double wave;
   if(kind==0)wave=(Math.sin(phase)+.15*Math.sin(phase*2)+.07*Math.sin(phase*3))*env*.83;
   else if(kind==1)wave=(Math.sin(phase)+.28*Math.sin(phase*2)+.10*Math.sin(phase*3))*env*Math.exp(-t*3.0);
   else if(kind==2)wave=(Math.sin(phase)+.4*Math.sin(phase*2.01)+.12*Math.sin(phase*3.99))*env*Math.exp(-t*4);
   else wave=(Math.sin(phase)+.2*Math.sin(phase*2))*env;
   left[start+i]+=wave*gain*(1-pan*.5);right[start+i]+=wave*gain*(1+pan*.5);
  }
 }
 private static void drum(float[] left,float[] right,double at,int kind,double gain,int salt,BooleanSupplier active){
  int start=(int)(at*RATE),count=(int)(RATE*(kind==0?.28:kind==1?.18:.055));long random=salt+31;double phase=0,prior=0;
  for(int i=0;i<count&&start+i<left.length;i++)if(start+i>=0){if((i&2047)==0)check(active);double t=i/(double)RATE;random^=random<<13;random^=random>>>7;random^=random<<17;double noise=(random&65535)/32768.0-1,wave;
   if(kind==0){phase+=2*Math.PI*(48+110*Math.exp(-t*35))/RATE;wave=Math.sin(phase)*Math.exp(-t*17);}
   else if(kind==1)wave=(noise*.75+Math.sin(t*2*Math.PI*185)*.25)*Math.exp(-t*24);
   else{wave=(noise-prior)*Math.exp(-t*75);prior=noise;}
   left[start+i]+=wave*gain;right[start+i]+=wave*gain;
  }
 }
 private RushSynth(){}
}
