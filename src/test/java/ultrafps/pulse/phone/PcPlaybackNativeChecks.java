package ultrafps.pulse.phone.audio;

import fr.zeffut.mcphone.client.music.PcStream;
import fr.zeffut.mcphone.client.music.Party;
import fr.zeffut.mcphone.client.apps.MusicApp;
import io.github.jaredmdobson.concentus.*;
import com.google.gson.JsonObject;
import java.lang.reflect.*;
import java.nio.ByteBuffer;

/** Native-only receiver injection checks: synthetic PCM/Opus, fake speakers, no capture/network. */
public final class PcPlaybackNativeChecks {
    private static int checks;
    private static Field field(String name)throws Exception{Field f=PcStream.class.getDeclaredField(name);f.setAccessible(true);return f;}
    private static void check(boolean value,String label){if(!value)throw new AssertionError(label);checks++;System.out.println("PC PLAYBACK NATIVE PASS "+label);}
    private static long count()throws Exception{return field("framesPlayed").getLong(null);}
    private static void await(java.util.function.BooleanSupplier condition,long timeout)throws Exception{long until=System.currentTimeMillis()+timeout;while(!condition.getAsBoolean()&&System.currentTimeMillis()<until)Thread.sleep(8);}
    private static void awaitFrames(long count)throws Exception{long until=System.currentTimeMillis()+2500;while(PcPlaybackNativeChecks.count()<count&&System.currentTimeMillis()<until)Thread.sleep(8);}
    private static void stopped()throws Exception{PcStream.listen(false);Field worker=field("playThread");long until=System.currentTimeMillis()+1000;while(worker.get(null)!=null&&System.currentTimeMillis()<until)Thread.sleep(8);check(worker.get(null)==null,"Receiver thread releases its upstream owner on leave");}
    private static void injectRaw()throws Exception{
        var source=PcMusicBridge.get();for(int i=0;i<15;i++)source.queue().offer(PcPlaybackChecks.tone());field("lastFrameAt").setLong(null,System.currentTimeMillis());Method start=PcStream.class.getDeclaredMethod("ensurePlayer");start.setAccessible(true);start.invoke(null);
    }
    private static void injectOpus()throws Exception{
        OpusEncoder encoder=new OpusEncoder(48000,2,OpusApplication.OPUS_APPLICATION_AUDIO);encoder.setBitrate(96000);short[] pcm=PcPlaybackChecks.tone();
        for(int seq=0;seq<3;seq++){
            ByteBuffer packet=ByteBuffer.allocate(3+5*1502);packet.putShort((short)seq).put((byte)5);
            for(int i=0;i<5;i++){byte[] encoded=new byte[1500];int size=encoder.encode(pcm,0,960,encoded,0,encoded.length);packet.putShort((short)size).put(encoded,0,size);}
            packet.flip();PcStream.onFrame(packet);
        }
    }
    public static int run()throws Exception{
        checks=0;Object captureThread=field("capThread").get(null),captureProcess=field("proc").get(null);
        Party party=Party.get();Field remote=Party.class.getDeclaredField("remote");remote.setAccessible(true);Object oldRemote=remote.get(party);
        try{
            PcStream.listen(false);check(PcMusicReceiver.hooked(),"Receiver mixin is active before any fake audio is fed");var raw=new PcPlaybackChecks.FakeProvider();PcMusicReceiver.testFactory(active->PcMusicOutput.open(raw,active));PcStream.listen(true);long before=count();injectRaw();awaitFrames(before+15);
            check(count()==before+15,"Real receiver hook plays exactly fifteen raw frames");check(raw.attempts.equals(java.util.List.of("default:48000:2","default:44100:2")),"Real hook tries default44.1k before other mixers");check(raw.successful()!=null&&raw.successful().bytes.size()==15*3528,"Actual receiver sends converted PCM to the fake line");stopped();check(raw.successful().closes==1,"Fake receiver output is closed once");
            var opus=new PcPlaybackChecks.FakeProvider();PcMusicReceiver.testFactory(active->PcMusicOutput.open(opus,active));PcStream.listen(true);before=count();injectOpus();awaitFrames(before+15);
            check(count()==before+15,"Actual onFrame Opus decoding reaches patched playback");check(opus.successful()!=null&&opus.successful().bytes.size()==15*3528,"Decoded Opus keeps exact20ms output frame sizes");short[] last=(short[])field("lastPcm").get(null);boolean signal=false;for(short sample:last)signal|=Math.abs(sample)>500;check(signal,"Synthetic Opus decodes actual signal rather than silent fallback");stopped();
            var failed=new PcPlaybackChecks.FakeProvider();failed.failAll=true;PcMusicReceiver.testFactory(active->PcMusicOutput.open(failed,active));PcStream.listen(true);before=count();injectRaw();await(()->PcMusicReceiver.problem()!=null,1000);
            check(count()==before&&PcMusicReceiver.problem()!=null&&PcMusicReceiver.problem().contains("speaker"),"Unavailable output is not reported as played");check(failed.lines.stream().allMatch(line->line.closes==1),"All failed device attempts close under the real hook");
            JsonObject fake=new JsonObject();fake.addProperty("kind","pc");remote.set(party,fake);Method message=MusicApp.class.getDeclaredMethod("remoteStatus",Party.class);message.setAccessible(true);String text=(String)message.invoke(new MusicApp(),party);check(text!=null&&text.contains("speaker"),"Actual Music UI status displays the actionable output error");
            int attempts=failed.attempts.size();Method ensure=PcStream.class.getDeclaredMethod("ensurePlayer");ensure.setAccessible(true);ensure.invoke(null);Thread.sleep(50);check(failed.attempts.size()==attempts,"Actual ensurePlayer injection backs off failed output attempts");stopped();
            check(field("capThread").get(null)==captureThread&&field("proc").get(null)==captureProcess,"Host capture process and thread were not touched");
        }finally{remote.set(party,oldRemote);PcStream.listen(false);PcMusicReceiver.shutdown();PcMusicReceiver.testFactory(null);}
        return checks;
    }
}
