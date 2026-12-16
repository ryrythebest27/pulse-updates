package ultrafps.pulse.phone.audio;

import java.io.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

/** Independent receiver scheduling, software gain and actionable output failure state. */
public final class PcMusicReceiver {
    private static final String NO_OUTPUT="PC music cannot open a speaker. Check Windows output, then leave and rejoin Listen together.";
    private static final String WRITE_FAILED="PC music output stopped. Check your speakers/headphones, then rejoin Listen together.";
    private static final AtomicLong generation=new AtomicLong();
    private static volatile PcMusicOutput.Opener factory=PcMusicOutput::open;
    private static volatile PcMusicOutput output;
    private static volatile Thread worker;
    private static volatile boolean requested;
    private static volatile long retryAt,quietFrames;
    private static volatile double effectiveVolume=1;
    private static volatile String problem;
    private static volatile boolean hookSeen;
    private PcMusicReceiver(){}
    public static String problem(){if(problem!=null)return problem;if(requested&&worker!=null&&effectiveVolume==0)return "PC music is muted. Raise phone Music volume and Minecraft Master/Records volume.";if(requested&&worker!=null&&quietFrames>=100)return "The host is sending quiet audio. Waiting for sound from their PC.";return null;}
    public static boolean canStart(){return requested&&System.currentTimeMillis()>=retryAt;}
    public static boolean hooked(){return hookSeen;}
    public static void listeningFromHook(boolean on){hookSeen=true;listening(on);}
    public static void listening(boolean on){boolean changed=requested!=on;requested=on;if(on&&changed){problem=null;retryAt=0;quietFrames=0;}else if(!on){stopOutput();problem=null;retryAt=0;quietFrames=0;}}
    public static void play(){
        try{run(PcMusicBridge.get(),factory);}catch(ReflectiveOperationException|RuntimeException failure){problem="This phone version's music receiver is unsupported. Update the phone and Pulse.";retryAt=System.currentTimeMillis()+5000;}
    }
    static void run(PcMusicSource source,PcMusicOutput.Opener opener){
        Thread owner=Thread.currentThread();long token=generation.get();PcMusicOutput owned=null;boolean opened=false;
        java.util.function.BooleanSupplier active=()->requested&&generation.get()==token&&source.owns(owner)&&source.listening()&&!owner.isInterrupted();
        worker=owner;
        try{
            if(!active.getAsBoolean()||System.currentTimeMillis()<retryAt)return;
            owned=opener.open(active);output=owned;opened=true;problem=null;double gain=PcMusicPcm.volume(source.volume());long buffering=System.nanoTime(),observedPacket=source.packetAt(),idleSince=System.nanoTime();boolean waiting=true;
            while(active.getAsBoolean()){
                long now=System.currentTimeMillis(),packet=source.packetAt();if(packet!=observedPacket){observedPacket=packet;idleSince=System.nanoTime();}boolean stale=now-packet>4000||System.nanoTime()-idleSince>4_000_000_000L;
                if(stale&&source.queue().isEmpty())break;
                // A short final batch must not wait forever for a full initial jitter buffer.
                if(waiting){
                    if(source.queue().size()<15&&now-source.packetAt()<300&&System.nanoTime()-buffering<300_000_000L){Thread.sleep(8);continue;}
                    if(source.queue().isEmpty()){Thread.sleep(8);continue;}
                }
                waiting=false;while(source.queue().size()>40)source.queue().poll();short[] pcm=source.queue().poll(30,TimeUnit.MILLISECONDS);
                if(pcm==null){if(!waiting){source.underrun();waiting=true;buffering=System.nanoTime();}continue;}
                if(pcm.length!=PcMusicPcm.SHORTS)throw new IOException("Invalid PC music receiver frame");
                effectiveVolume=PcMusicPcm.volume(source.volume());var frame=PcMusicPcm.render(pcm,owned.rate,owned.channels,gain,effectiveVolume);gain=frame.gain();
                owned.write(frame.bytes(),active);source.played(pcm,frame.outputLevel());quietFrames=frame.inputLevel()<.00003?Math.min(10000,quietFrames+1):0;
            }
        }catch(InterruptedException|InterruptedIOException stopped){Thread.currentThread().interrupt();}
        catch(IOException|RuntimeException failure){if(active.getAsBoolean()){problem=opened?WRITE_FAILED:NO_OUTPUT;retryAt=System.currentTimeMillis()+5000;}}
        finally{if(owned!=null)owned.close();if(output==owned)output=null;if(worker==owner)worker=null;source.finished(owner);}
    }
    private static void stopOutput(){
        generation.incrementAndGet();Thread thread=worker;if(thread!=null)thread.interrupt();PcMusicOutput owned=output;output=null;if(owned!=null){Thread closer=new Thread(owned::close,"Pulse PC music close");closer.setDaemon(true);closer.start();}
    }
    public static void shutdown(){requested=false;stopOutput();try{PcMusicBridge.get().queue().clear();}catch(ReflectiveOperationException|RuntimeException ignored){}}
    static void testFactory(PcMusicOutput.Opener replacement){factory=replacement==null?PcMusicOutput::open:replacement;retryAt=0;problem=null;}
}
