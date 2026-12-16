package ultrafps.pulse.phone.audio;

import javax.sound.sampled.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;

/** Owns exactly one playback line; never changes a mixer or system volume. */
public final class PcMusicOutput implements AutoCloseable {
    public interface Lines {
        SourceDataLine defaultLine(AudioFormat format)throws Exception;
        List<Mixer.Info> mixers();
        SourceDataLine mixerLine(Mixer.Info mixer,AudioFormat format)throws Exception;
    }
    @FunctionalInterface interface Opener {PcMusicOutput open(BooleanSupplier active)throws IOException;}
    public static final Lines SYSTEM=new Lines(){
        public SourceDataLine defaultLine(AudioFormat format)throws Exception{return AudioSystem.getSourceDataLine(format);}
        public List<Mixer.Info> mixers(){return Arrays.asList(AudioSystem.getMixerInfo());}
        public SourceDataLine mixerLine(Mixer.Info info,AudioFormat format)throws Exception{Mixer mixer=AudioSystem.getMixer(info);DataLine.Info type=new DataLine.Info(SourceDataLine.class,format);if(!mixer.isLineSupported(type))throw new LineUnavailableException();return (SourceDataLine)mixer.getLine(type);}
    };
    private static final int[][] FORMATS={{48000,2},{44100,2},{48000,1},{44100,1}};
    private final SourceDataLine line;
    private final AtomicBoolean closed=new AtomicBoolean();
    public final int rate,channels;
    private PcMusicOutput(SourceDataLine line,int rate,int channels){this.line=line;this.rate=rate;this.channels=channels;}
    public static PcMusicOutput open(BooleanSupplier active)throws IOException{return open(SYSTEM,active);}
    public static PcMusicOutput open(Lines provider,BooleanSupplier active)throws IOException {
        // All supported formats on the user's default device precede every other mixer.
        for(int[] format:FORMATS){PcMusicOutput output=attempt(provider,null,format,active);if(output!=null)return output;}
        List<Mixer.Info> mixers;
        try{mixers=provider.mixers();}catch(RuntimeException failure){mixers=List.of();}
        for(Mixer.Info mixer:mixers.stream().limit(128).toList())for(int[] format:FORMATS){PcMusicOutput output=attempt(provider,mixer,format,active);if(output!=null)return output;}
        throw new IOException("No real PC music playback output is available");
    }
    private static PcMusicOutput attempt(Lines provider,Mixer.Info mixer,int[] values,BooleanSupplier active)throws IOException {
        if(!active.getAsBoolean())throw new InterruptedIOException("Playback stopped");SourceDataLine candidate=null;
        try{
            int rate=values[0],channels=values[1];AudioFormat format=new AudioFormat(rate,16,channels,true,false);candidate=mixer==null?provider.defaultLine(format):provider.mixerLine(mixer,format);candidate.open(format,rate/50*channels*2*8);
            if(!active.getAsBoolean())throw new InterruptedIOException("Playback stopped");candidate.start();return new PcMusicOutput(candidate,rate,channels);
        }catch(Exception failure){if(candidate!=null)try{candidate.close();}catch(RuntimeException ignored){}if(failure instanceof InterruptedIOException stopped)throw stopped;return null;}
    }
    public void write(byte[] pcm,BooleanSupplier active)throws IOException {
        if(pcm==null||pcm.length>3840||pcm.length%(channels*2)!=0)throw new IOException("Invalid PC music output frame");int offset=0;
        while(offset<pcm.length){if(closed.get()||!active.getAsBoolean())throw new InterruptedIOException("Playback stopped");int count=line.write(pcm,offset,pcm.length-offset);if(count<=0||count>pcm.length-offset||count%(channels*2)!=0)throw new IOException("The PC music output stopped accepting audio");offset+=count;}
    }
    @Override public void close(){if(closed.compareAndSet(false,true))try{line.close();}catch(RuntimeException ignored){}}
}
