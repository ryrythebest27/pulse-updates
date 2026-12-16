package ultrafps.pulse.phone.audio;

import java.lang.reflect.*;
import java.util.concurrent.BlockingQueue;

/** Fixed, version-checked receiver fields only. No capture/session/account access. */
final class PcMusicBridge implements PcMusicSource {
    private static volatile PcMusicBridge instance;
    private final Class<?> target;
    private final Field queue,thread,listen,packetAt,played,underruns,level,lastPcm;
    private final Method volume;
    private PcMusicBridge()throws ReflectiveOperationException {
        target=Class.forName("fr.zeffut.mcphone.client.music.PcStream",false,PcMusicBridge.class.getClassLoader());
        queue=field("queue",java.util.concurrent.ArrayBlockingQueue.class);thread=field("playThread",Thread.class);listen=field("listen",boolean.class);packetAt=field("lastFrameAt",long.class);played=field("framesPlayed",long.class);underruns=field("underruns",long.class);level=field("level",double.class);lastPcm=field("lastPcm",short[].class);
        Class<?> player=Class.forName("fr.zeffut.mcphone.client.music.Player",false,PcMusicBridge.class.getClassLoader());volume=player.getDeclaredMethod("volume");if(!Modifier.isStatic(volume.getModifiers())||volume.getReturnType()!=float.class)throw new NoSuchMethodException("Unexpected music volume method");volume.setAccessible(true);
    }
    private Field field(String name,Class<?> type)throws ReflectiveOperationException {Field field=target.getDeclaredField(name);if(!Modifier.isStatic(field.getModifiers())||field.getType()!=type)throw new NoSuchFieldException("Unexpected receiver field "+name);field.setAccessible(true);return field;}
    static PcMusicBridge get()throws ReflectiveOperationException {PcMusicBridge b=instance;if(b==null)synchronized(PcMusicBridge.class){b=instance;if(b==null)instance=b=new PcMusicBridge();}return b;}
    @Override @SuppressWarnings("unchecked") public BlockingQueue<short[]> queue(){try{return (BlockingQueue<short[]>)queue.get(null);}catch(IllegalAccessException e){throw new IllegalStateException(e);}}
    @Override public boolean owns(Thread owner){try{return thread.get(null)==owner;}catch(IllegalAccessException e){throw new IllegalStateException(e);}}
    @Override public boolean listening(){try{return listen.getBoolean(null);}catch(IllegalAccessException e){throw new IllegalStateException(e);}}
    @Override public long packetAt(){try{return packetAt.getLong(null);}catch(IllegalAccessException e){throw new IllegalStateException(e);}}
    @Override public double volume(){try{return ((Number)volume.invoke(null)).doubleValue();}catch(ReflectiveOperationException|RuntimeException e){return 0;}}
    @Override public void played(short[] pcm,double value){try{played.setLong(null,Math.min(Long.MAX_VALUE-1,played.getLong(null))+1);level.setDouble(null,PcMusicPcm.volume(value));lastPcm.set(null,pcm.clone());}catch(IllegalAccessException e){throw new IllegalStateException(e);}}
    @Override public void underrun(){try{underruns.setLong(null,Math.min(Long.MAX_VALUE-1,underruns.getLong(null))+1);}catch(IllegalAccessException e){throw new IllegalStateException(e);}}
    @Override public void finished(Thread owner){synchronized(target){try{if(thread.get(null)==owner){thread.set(null,null);level.setDouble(null,0);}}catch(IllegalAccessException e){throw new IllegalStateException(e);}}}
}
