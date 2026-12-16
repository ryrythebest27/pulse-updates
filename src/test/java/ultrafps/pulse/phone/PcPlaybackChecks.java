package ultrafps.pulse.phone.audio;

import java.io.*;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.*;
import javax.sound.sampled.*;

/** Pure fake-speaker tests. No capture/playback device is opened. */
public final class PcPlaybackChecks {
    private static int checks;
    private static void check(boolean value,String label){if(!value)throw new AssertionError(label);checks++;}
    private interface Attempt{void run()throws Exception;}
    private static void reject(Attempt action,String label)throws Exception{boolean failed=false;try{action.run();}catch(IOException|IllegalArgumentException expected){failed=true;}check(failed,label);}
    public static short[] tone(){short[] samples=new short[1920];for(int i=0;i<960;i++){short sample=(short)(Math.sin(i*Math.PI*2*440/48000)*24000);samples[i*2]=sample;samples[i*2+1]=sample;}return samples;}
    public static final class FakeLine implements InvocationHandler {
        public final ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        public AudioFormat format;public int opens,starts,closes,writes,maxWrite=3840;public boolean failOpen,failWrite,zeroWrite,closed,block;
        public final CountDownLatch writing=new CountDownLatch(1),released=new CountDownLatch(1);
        public SourceDataLine line(){return (SourceDataLine)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{SourceDataLine.class},this);}
        @Override public Object invoke(Object proxy,Method method,Object[] args)throws Exception {
            return switch(method.getName()){
                case "open"->{opens++;if(failOpen)throw new LineUnavailableException("Fixture cannot open");format=(AudioFormat)args[0];yield null;}
                case "start"->{starts++;yield null;}
                case "close"->{closes++;closed=true;released.countDown();yield null;}
                case "write"->{writes++;writing.countDown();if(block)released.await(2,TimeUnit.SECONDS);if(failWrite)throw new IllegalStateException("Fixture device disconnected");if(zeroWrite)yield 0;int size=Math.min((int)args[2],maxWrite);if(!closed)bytes.write((byte[])args[0],(int)args[1],size);yield closed?0:size;}
                case "getFormat"->format;case "isOpen","isRunning","isActive"->!closed;case "getBufferSize","available"->38400;case "getFramePosition"->0;case "getLongFramePosition","getMicrosecondPosition"->0L;case "getLevel"->0f;case "getControls"->new Control[0];case "getLineInfo"->new DataLine.Info(SourceDataLine.class,new AudioFormat(48000,16,2,true,false));case "toString"->"FakeSourceDataLine";case "hashCode"->System.identityHashCode(proxy);case "equals"->proxy==args[0];default->null;
            };
        }
    }
    public static final class FakeProvider implements PcMusicOutput.Lines {
        public final ArrayList<String> attempts=new ArrayList<>();public final ArrayList<FakeLine> lines=new ArrayList<>();public int defaultRate=44100,defaultChannels=2,mixerRate=-1,mixerChannels=2;public boolean failAll,zeroWrite,block,failWrite;
        private final Mixer.Info device=new Mixer.Info("Fake second mixer","Pulse tests","No actual device","1"){};
        private SourceDataLine line(String origin,AudioFormat format){String key=origin+":"+(int)format.getSampleRate()+":"+format.getChannels();attempts.add(key);FakeLine fake=new FakeLine();fake.failOpen=failAll||((origin.equals("default")?defaultRate:mixerRate)!=(int)format.getSampleRate())||((origin.equals("default")?defaultChannels:mixerChannels)!=format.getChannels());fake.zeroWrite=zeroWrite;fake.block=block;fake.failWrite=failWrite;lines.add(fake);return fake.line();}
        public SourceDataLine defaultLine(AudioFormat format){return line("default",format);}
        public List<Mixer.Info> mixers(){return List.of(device);}
        public SourceDataLine mixerLine(Mixer.Info info,AudioFormat format){return line("mixer",format);}
        public FakeLine successful(){return lines.stream().filter(l->!l.failOpen).findFirst().orElse(null);}
    }
    private static final class Source implements PcMusicSource {
        final BlockingQueue<short[]> queue=new ArrayBlockingQueue<>(80);volatile Thread owner;volatile boolean on=true;volatile int played,underruns;volatile boolean finished;double volume=.8,level;long at=System.currentTimeMillis();int stopAt=15;
        public BlockingQueue<short[]> queue(){return queue;}public boolean owns(Thread thread){return owner==thread;}public boolean listening(){return on;}public long packetAt(){return at;}public double volume(){return volume;}public void played(short[] pcm,double level){played++;this.level=level;if(played>=stopAt)on=false;}public void underrun(){underruns++;}public void finished(Thread thread){finished=true;if(owner==thread)owner=null;}
    }
    public static void main(String[] args)throws Exception{
        pcm();outputs();receiver();System.out.println("PC PLAYBACK CHECKS="+checks+" PASS; fake output only, no devices opened");
    }
    private static void pcm()throws Exception{
        short[] tone=tone();var out=PcMusicPcm.render(tone,48000,2,1,1);check(out.bytes().length==3840,"48k stereo exact frame length");check(out.inputLevel()>0&&out.outputLevel()==out.inputLevel(),"Unit gain preserves RMS");
        for(int i=0;i<tone.length;i++){int p=i*2;check((short)((out.bytes()[p]&255)|(out.bytes()[p+1]<<8))==tone[i],"Stereo passthrough preserves each signed sample");}
        check(PcMusicPcm.render(tone,44100,2,1,1).bytes().length==3528,"44.1k stereo preserves20ms");check(PcMusicPcm.render(tone,48000,1,1,1).bytes().length==1920,"48k mono frame length");check(PcMusicPcm.render(tone,44100,1,1,1).bytes().length==1764,"44.1k mono frame length");
        short[] opposite=tone.clone();for(int i=1;i<opposite.length;i+=2)opposite[i]=(short)-opposite[i];byte[] mono=PcMusicPcm.render(opposite,44100,1,1,1).bytes();boolean silent=true;for(byte b:mono)silent&=b==0;check(silent,"Opposite channels downmix without clipping");
        for(double volume:new double[]{Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY,-2,0}){var quiet=PcMusicPcm.render(tone,48000,2,volume,volume);check(quiet.gain()==0&&quiet.outputLevel()==0,"Non-finite/negative gain is silent");}
        check(PcMusicPcm.render(tone,48000,2,20,20).gain()==1,"Excessive volume is clamped");var ramp=PcMusicPcm.render(tone,48000,2,0,1);check(ramp.gain()>0&&ramp.gain()<1&&ramp.outputLevel()<out.outputLevel(),"Volume transitions ramp smoothly");check(PcMusicPcm.render(new short[0],44100,1,0,1).bytes().length==0,"Empty PCM safe");
        reject(()->PcMusicPcm.render(new short[3],48000,2,1,1),"Partial stereo rejected");reject(()->PcMusicPcm.render(new short[1922],48000,2,1,1),"Oversize frame rejected");reject(()->PcMusicPcm.render(tone,22050,2,1,1),"Unsupported output rate rejected");
    }
    private static void outputs()throws Exception{
        FakeProvider provider=new FakeProvider();try(var speaker=PcMusicOutput.open(provider,()->true)){check(speaker.rate==44100&&speaker.channels==2,"Default44.1k stereo fallback selected");check(provider.attempts.equals(List.of("default:48000:2","default:44100:2")),"Default formats precede other mixers");check(provider.lines.get(0).closes==1,"Failed default line is closed");speaker.write(PcMusicPcm.render(tone(),speaker.rate,speaker.channels,1,1).bytes(),()->true);check(provider.successful().bytes.size()==3528,"Real PCM reaches selected fake line");}check(provider.successful().closes==1,"Successful line closes once");
        provider=new FakeProvider();provider.defaultRate=-1;provider.mixerRate=48000;provider.mixerChannels=1;try(var speaker=PcMusicOutput.open(provider,()->true)){check(provider.attempts.subList(0,4).stream().allMatch(s->s.startsWith("default")),"Every default format exhausted before another mixer");check(speaker.rate==48000&&speaker.channels==1,"Other mixer mono fallback works");}
        FakeProvider failed=new FakeProvider();failed.failAll=true;reject(()->PcMusicOutput.open(failed,()->true),"No output reports an error");check(failed.lines.stream().allMatch(l->l.closes==1),"All failed candidates closed");
        FakeProvider cancelled=new FakeProvider();reject(()->PcMusicOutput.open(cancelled,()->false),"Opening respects cancellation");check(cancelled.attempts.isEmpty(),"Cancelled open touches no device");
        FakeProvider partial=new FakeProvider();partial.defaultRate=48000;try(var speaker=PcMusicOutput.open(partial,()->true)){partial.successful().maxWrite=128;speaker.write(new byte[3840],()->true);check(partial.successful().writes==30,"Partial line writes complete without data loss");partial.successful().zeroWrite=true;reject(()->speaker.write(new byte[3840],()->true),"Zero-progress line write fails safely");}
    }
    private static Thread run(Source source,FakeProvider provider){PcMusicReceiver.listening(false);PcMusicReceiver.listening(true);Thread t=new Thread(()->PcMusicReceiver.run(source,active->PcMusicOutput.open(provider,active)),"Fake receiver");source.owner=t;t.start();return t;}
    private static void receiver()throws Exception{
        Source source=new Source();for(int i=0;i<15;i++)source.queue.add(tone());FakeProvider provider=new FakeProvider();Thread thread=run(source,provider);thread.join(1500);check(!thread.isAlive()&&source.played==15&&source.finished,"Full buffered stream plays and stops");check(provider.successful().bytes.size()==15*3528&&provider.successful().closes==1,"Converted frames and output cleanup exact");check(PcMusicReceiver.problem()==null,"Successful output has no error");
        source=new Source();source.stopAt=1;source.at=System.currentTimeMillis()-1000;source.queue.add(tone());provider=new FakeProvider();thread=run(source,provider);thread.join(700);check(!thread.isAlive()&&source.played==1,"Short final batch does not wait forever for15frames");
        source=new Source();for(int i=0;i<15;i++)source.queue.add(tone());provider=new FakeProvider();provider.failAll=true;thread=run(source,provider);thread.join(700);check(!thread.isAlive()&&source.played==0&&PcMusicReceiver.problem().contains("speaker"),"No speaker is visible and never counted as playback");check(!PcMusicReceiver.canStart(),"Repeated packet callbacks respect retry backoff");
        source=new Source();source.queue.add(new short[15]);source.at=System.currentTimeMillis()-1000;provider=new FakeProvider();thread=run(source,provider);thread.join(700);check(PcMusicReceiver.problem()!=null&&provider.successful().bytes.size()==0,"Malformed PCM never reaches output");
        source=new Source();for(int i=0;i<15;i++)source.queue.add(tone());provider=new FakeProvider();provider.failWrite=true;thread=run(source,provider);thread.join(700);check(source.played==0&&PcMusicReceiver.problem().contains("stopped"),"Disconnected output has actionable status");
        source=new Source();source.stopAt=1;source.at=System.currentTimeMillis()-1000;source.volume=Double.NaN;source.queue.add(tone());provider=new FakeProvider();thread=run(source,provider);thread.join(700);check(source.played==1&&source.level==0,"NaN music setting cannot produce amplified/invalid audio");
        source=new Source();for(int i=0;i<15;i++)source.queue.add(tone());provider=new FakeProvider();provider.block=true;thread=run(source,provider);long until=System.currentTimeMillis()+700;while(provider.successful()==null&&System.currentTimeMillis()<until)Thread.sleep(5);check(provider.successful()!=null&&provider.successful().writing.await(700,TimeUnit.MILLISECONDS),"Blocking fixture entered write");PcMusicReceiver.listening(false);thread.join(1000);check(!thread.isAlive()&&provider.successful().closed,"Leaving playback closes and unblocks its own output");
        PcMusicReceiver.testFactory(null);PcMusicReceiver.listening(false);
    }
}
