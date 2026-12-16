package ultrafps.pulse.phone.apps.rhythm;

import javax.sound.sampled.*;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import fr.zeffut.mcphone.client.music.*;

/** Original tracks use a device playback clock; installed discs retain MC Phone's clock. */
public final class RushAudio implements AutoCloseable {
    // Rapid Play/Close requests cannot create parallel full-song buffers or unbounded workers.
    private static final ThreadPoolExecutor AUDIO=new ThreadPoolExecutor(1,1,0,TimeUnit.MILLISECONDS,
        new ArrayBlockingQueue<>(1),r->{Thread t=new Thread(r,"Pulse original rhythm audio");t.setDaemon(true);return t;},new ThreadPoolExecutor.AbortPolicy());
    private volatile SourceDataLine line;
    private volatile boolean stopped=true,loading,ended;
    private volatile String error="";
    private Future<?> pending;
    private Track external;
    private Runnable previousEnd,ownedEnd;
    private volatile double start,lastPosition;
    private volatile long generation;

    public boolean loading(){return loading||external!=null&&Player.get().loading();}
    public String error(){return error;}
    public boolean ended(){return ended;}
    public double position(){if(external!=null)return Player.get().position();var l=line;return l==null?lastPosition:start+l.getLongFramePosition()/(double)RushSynth.RATE;}

    public synchronized void play(String song,Track external,double position,DoubleSupplier volume){
        if(!Double.isFinite(position)||position<0||volume==null)throw new IllegalArgumentException("Invalid playback request");
        close();this.external=external;start=lastPosition=position;error="";stopped=false;loading=true;ended=false;long ticket=++generation;
        if(external!=null){previousEnd=Player.get().onEnd;ownedEnd=()->{if(ticket==generation)ended=true;};Player.get().onEnd=ownedEnd;Player.get().play(external,position,true);loading=false;return;}
        Player.get().stop();try{net.minecraft.client.Minecraft.getInstance().getMusicManager().stopPlaying();}catch(Exception ignored){}
        try{pending=AUDIO.submit(()->run(song,position,volume,ticket));}
        catch(RejectedExecutionException busy){stopped=true;loading=false;error="The previous audio output is still closing. Try Play again.";}
    }

    private void run(String song,double position,DoubleSupplier volume,long ticket){
        BooleanSupplier active=()->!stopped&&ticket==generation&&!Thread.currentThread().isInterrupted();
        SourceDataLine out=null;
        try{
            byte[] pcm=RushSynth.render(song,RushSongs.get(song).duration(),active);
            if(!active.getAsBoolean())return;
            AudioFormat format=new AudioFormat(RushSynth.RATE,16,2,true,false);
            out=AudioSystem.getSourceDataLine(format);out.open(format,RushSynth.RATE/10*4);
            synchronized(this){if(!active.getAsBoolean())return;line=out;out.start();loading=false;}
            int at=(int)Math.clamp(Math.floor(position*RushSynth.RATE)*4,0,pcm.length);
            byte[] chunk=new byte[1024*4];float gain=0;
            while(active.getAsBoolean()&&at<pcm.length){
                int count=Math.min(chunk.length,pcm.length-at);double raw=volume.getAsDouble();float target=Double.isFinite(raw)?(float)Math.clamp(raw,0,1):0;
                for(int i=0;i<count;i+=2){gain+=(target-gain)*.0009f;int sample=(short)((pcm[at+i]&255)|(pcm[at+i+1]<<8));int v=(int)(sample*gain);chunk[i]=(byte)v;chunk[i+1]=(byte)(v>>8);}
                int offset=0;while(offset<count&&active.getAsBoolean()){int n=out.write(chunk,offset,count-offset);if(n<=0)throw new IllegalStateException("Audio output stopped");offset+=n;}at+=count;
            }
            if(active.getAsBoolean()){out.drain();if(active.getAsBoolean()){lastPosition=pcm.length/(double)(RushSynth.RATE*4);ended=true;}}
        }catch(CancellationException cancelled){/* Closing/replacing a song is expected. */}
        catch(Exception unavailable){if(active.getAsBoolean())error="No audio output is available. Playback was paused.";}
        finally{
            if(out!=null){try{if(ticket==generation&&!ended)lastPosition=start+out.getLongFramePosition()/(double)RushSynth.RATE;}catch(RuntimeException ignored){}finally{release(out);}}
            synchronized(this){if(ticket==generation){loading=false;line=null;}}
        }
    }

    private static void release(SourceDataLine out){try{out.stop();}catch(RuntimeException ignored){}try{out.flush();}catch(RuntimeException ignored){}try{out.close();}catch(RuntimeException ignored){}}
    @Override public synchronized void close(){
        stopped=true;generation++;
        Future<?> job=pending;pending=null;if(job!=null){job.cancel(true);AUDIO.remove((Runnable)job);AUDIO.purge();}
        SourceDataLine out=line;line=null;if(out!=null)release(out);
        if(external!=null){Player.get().stop();if(Player.get().onEnd==ownedEnd)Player.get().onEnd=previousEnd;external=null;previousEnd=ownedEnd=null;}
        loading=false;
    }
}
