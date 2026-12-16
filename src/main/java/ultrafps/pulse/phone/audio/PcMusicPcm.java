package ultrafps.pulse.phone.audio;

/** Independent bounded 48 kHz stereo PCM renderer with common output formats. */
public final class PcMusicPcm {
    public static final int RATE=48000,CHANNELS=2,SAMPLES=960,SHORTS=SAMPLES*CHANNELS;
    public record Rendered(byte[] bytes,double gain,double inputLevel,double outputLevel){}
    private PcMusicPcm(){}
    public static double volume(double value){return Double.isFinite(value)?Math.clamp(value,0,1):0;}
    public static Rendered render(short[] stereo,int rate,int channels,double currentGain,double targetGain){
        if(stereo==null||stereo.length>SHORTS||(stereo.length&1)!=0||rate!=48000&&rate!=44100||channels<1||channels>2)throw new IllegalArgumentException("Unsupported PC music PCM");
        currentGain=volume(currentGain);targetGain=volume(targetGain);int count=stereo.length/2,outCount=(int)Math.round(count*rate/(double)RATE);byte[] bytes=new byte[outCount*channels*2];double[] gain=new double[count];long square=0;
        for(int i=0;i<count;i++){currentGain+=(targetGain-currentGain)*.003;gain[i]=currentGain;long left=stereo[i*2],right=stereo[i*2+1];square+=left*left+right*right;}
        double outSquare=0;
        for(int i=0;i<outCount;i++){
            double at=i*RATE/(double)rate;int a=Math.min(count-1,(int)at),b=Math.min(count-1,a+1);double fraction=at-a;
            for(int ch=0;ch<channels;ch++){
                double first=channels==1?(stereo[a*2]+(double)stereo[a*2+1])*.5:stereo[a*2+ch];double second=channels==1?(stereo[b*2]+(double)stereo[b*2+1])*.5:stereo[b*2+ch];
                double scale=gain[a]*(1-fraction)+gain[b]*fraction;int sample=Math.clamp((int)Math.round((first*(1-fraction)+second*fraction)*scale),-32768,32767);int pos=(i*channels+ch)*2;bytes[pos]=(byte)sample;bytes[pos+1]=(byte)(sample>>8);outSquare+=(double)sample*sample;
            }
        }
        double input=stereo.length==0?0:Math.sqrt(square/(double)stereo.length)/32768.0,output=outCount==0?0:Math.sqrt(outSquare/(outCount*channels))/32768.0;
        return new Rendered(bytes,currentGain,Math.clamp(input,0,1),Math.clamp(output,0,1));
    }
}
