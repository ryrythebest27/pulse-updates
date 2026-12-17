package ultrafps.pulse.phone.clips;

import fr.zeffut.mcphone.client.PhoneState;
import fr.zeffut.mcphone.client.ui.PhoneOS;
import java.io.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.GameRenderer;
import ultrafps.pulse.Pulse;

/** Local, account-scoped gameplay recordings. All encoder work stays off the render thread. */
public final class ClipsClient implements ClipsUi.Service {
    public static final ClipsClient INSTANCE=new ClipsClient();
    private static ExecutorService worker(String name){return Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,name);t.setDaemon(true);return t;});}
    private final ExecutorService recordings=worker("Pulse clip recording"),exports=worker("Pulse clip export"),previews=worker("Pulse clip preview");
    private UUID account;
    private Path root,game;
    private ClipsStore store;
    private volatile RecordJob record;
    private volatile ExportJob export;
    private volatile ClipsUi.Capture capture=ClipsUi.Capture.IDLE;
    private volatile ClipsUi.Export exporting=ClipsUi.Export.IDLE;
    private volatile long duration=30_000;
    private volatile double progress;
    private volatile String message="Record gameplay locally. Nothing is uploaded.",exported="";
    private volatile boolean shuttingDown;
    private volatile boolean gameAudio=true;
    private final AtomicLong previewEpoch=new AtomicLong();
    private final AtomicReference<PreviewRequest> requested=new AtomicReference<>();
    private final AtomicBoolean previewRunning=new AtomicBoolean();
    private volatile ClipsUi.Frame frame;
    private volatile ClipVideoProcess decoder;
    private String decodedId="";
    private long decodedEpoch=-1;
    private ClipsClient(){ClipsUi.install(this);}
    private record PreviewRequest(Path game,Path root,String id,long millis,long epoch){}
    private static final class RecordJob {
        final Path game,root;final ClipsStore store;final String id=UUID.randomUUID().toString();final int width,height,seconds;final Object world;final boolean audio;
        final CountDownLatch done=new CountDownLatch(1);
        volatile ClipVideoProcess process;volatile boolean cancelled,stopping,audioAvailable;volatile long countdown,started;
        ClipReadback readback;
        RecordJob(Path game,Path root,ClipsStore store,int width,int height,int seconds,Object world,boolean audio){this.game=game;this.root=root;this.store=store;this.width=width;this.height=height;this.seconds=seconds;this.world=world;this.audio=audio;}
    }
    private static final class ExportJob {
        final Path game,root;final ClipsStore store;final String id,destination=UUID.randomUUID().toString();final ClipsState.Edit edit;
        volatile ClipVideoProcess process;volatile boolean cancelled;
        ExportJob(Path game,Path root,ClipsStore store,String id,ClipsState.Edit edit){this.game=game;this.root=root;this.store=store;this.id=id;this.edit=edit.copy();}
    }
    public static void tick(Minecraft mc){INSTANCE.update(mc);}
    private synchronized void update(Minecraft mc){
        if(shuttingDown)return;if(ClipsModule.instance!=null)gameAudio=ClipsModule.instance.audio.v;UUID who=mc.getUser().getProfileId();
        if(!who.equals(account)){
            stop();cancelExport();releasePreview();record=null;export=null;capture=ClipsUi.Capture.IDLE;exporting=ClipsUi.Export.IDLE;account=who;store=null;root=null;
            try{game=FabricLoader.getInstance().getGameDir().toRealPath();root=ClipVideoBundle.accountRoot(FabricLoader.getInstance().getConfigDir(),who);store=new ClipsStore(root);message=store.blocked()?store.status():"Record gameplay locally. Nothing is uploaded.";}
            catch(IOException|RuntimeException failure){message="Local clips folder could not be opened.";}
        }
        RecordJob job=record;if(job==null)return;
        if((mc.level!=job.world||mc.player==null)&&!job.stopping){message="World closed; finishing the clip.";stop();return;}
        if(capture==ClipsUi.Capture.COUNTDOWN&&System.nanoTime()>=job.countdown){capture=ClipsUi.Capture.RECORDING;job.started=System.nanoTime();message=job.audioAvailable?"Recording game video and game audio.":"Recording video only; this clip will be silent.";}
        if(capture==ClipsUi.Capture.RECORDING){long first=job.process.startNanos();if(first>0&&(System.nanoTime()-first>=job.seconds*1_000_000_000L||job.process.reachedLimit()))stop();else if(first==0&&System.nanoTime()-job.started>10_000_000_000L){message="No game frame was available. Recording cancelled.";stop();}}
    }
    @Override public synchronized ClipsUi.Status snapshot(){
        long elapsed=0;RecordJob job=record;if(job!=null&&job.process!=null&&job.process.startNanos()>0)elapsed=Math.min(duration,Math.max(0,(System.nanoTime()-job.process.startNanos())/1_000_000));
        return new ClipsUi.Status(!shuttingDown&&ClipVideoBundle.supported()&&store!=null&&!store.blocked(),capture,elapsed,duration,exporting,progress,exported,message);
    }
    @Override public synchronized List<ClipsState.Clip> clips(){return store==null?List.of():store.clips();}
    public synchronized void gameAudio(boolean enabled){gameAudio=enabled;}
    @Override public synchronized boolean start(int seconds){
        Minecraft mc=Minecraft.getInstance();if(!snapshot().available()||snapshot().busy()||export!=null||mc.level==null||mc.player==null||!Set.of(15,30,60,120).contains(seconds))return false;
        if(store.clips().size()>=ClipsState.CAP){message="Clip library is full. Delete a clip before recording.";return false;}
        var main=mc.gameRenderer.mainRenderTarget();ClipReadback.Size size;
        try{size=ClipReadback.sizeFor(main.width,main.height);}catch(RuntimeException failure){message="The game window size cannot be recorded.";return false;}
        releasePreview();RecordJob job=new RecordJob(game,root,store,main.width,main.height,seconds,mc.level,gameAudio);record=job;duration=seconds*1000L;capture=ClipsUi.Capture.STARTING;message="Starting the local recorder…";
        recordings.execute(()->record(job,size));return true;
    }
    private void record(RecordJob job,ClipReadback.Size size){
        try(var process=ClipVideoProcess.record(job.game,job.root,job.id,size.width(),size.height(),job.seconds,job.audio)){
            job.process=process;var ready=process.awaitReady(Duration.ofSeconds(20));boolean audio=ClipVideoWire.bool(ready,"audio");job.audioAvailable=audio;
            process.onProgress(o->{if(o.has("audio")&&!o.get("audio").getAsBoolean()){job.audioAvailable=false;if(record==job)message="Game audio stopped; finishing a usable silent video.";}});
            if(job.cancelled){process.cancel();return;}
            Minecraft.getInstance().execute(()->{synchronized(this){if(record!=job||job.cancelled||shuttingDown){job.cancelled=true;process.cancel();return;}
                job.readback=new ClipReadback(job.width,job.height,size,job.world,new ClipReadback.Sink(){public boolean offer(ClipReadback.Frame frame){return !job.stopping&&!job.cancelled&&process.offer(frame);}public void failed(String reason){message=reason;stop();}});
                PhoneState.setOpen(false);var mc=Minecraft.getInstance();if(mc.gui.screen()!=null&&Set.of("fr.zeffut.mcphone.client.PhoneScreen","ultrafps.pulse.screen.PulseMenuScreen").contains(mc.gui.screen().getClass().getName()))mc.gui.setScreen(null);
                job.countdown=System.nanoTime()+3_000_000_000L;capture=ClipsUi.Capture.COUNTDOWN;message=audio?"Recording starts in 3 seconds. Game audio only.":job.audio?"Recording starts in 3 seconds. Game audio is unavailable; video will be silent.":"Recording starts in 3 seconds. Video only.";
            }});
            var media=process.awaitComplete(Duration.ofSeconds(job.seconds+45));
            if(!job.cancelled){Path file=ClipVideoBundle.file(job.root,job.id);var clip=new ClipsState.Clip(job.id,"Gameplay clip",System.currentTimeMillis(),media.millis(),media.width(),media.height(),media.fps(),Files.size(file));clip.audio=media.audio();
                if(!job.store.add(clip))throw new IOException("Clip metadata could not be saved");
                finish(job,true,media.audio()?"Clip saved with game audio.":"Clip saved. This recording has no audio.");
            }
        }catch(IOException|RuntimeException failure){if(!job.cancelled){Pulse.LOG.warn("Local clip recording failed",failure);finish(job,false,"Recording could not finish. Previously saved clips are kept.");}}
        finally{if(job.cancelled)finish(job,true,"Recording cancelled.");job.done.countDown();}
    }
    private void finish(RecordJob job,boolean success,String note){Minecraft.getInstance().execute(()->{synchronized(this){if(job.readback!=null){job.readback.close();job.readback=null;}if(record==job){record=null;capture=success?ClipsUi.Capture.IDLE:ClipsUi.Capture.ERROR;message=note;}}});}
    @Override public synchronized boolean stop(){
        RecordJob job=record;if(job==null||job.stopping)return false;job.stopping=true;
        if(job.readback!=null){job.readback.close();job.readback=null;}
        if(capture==ClipsUi.Capture.STARTING||capture==ClipsUi.Capture.COUNTDOWN||job.process==null||job.process.submitted()==0){job.cancelled=true;if(job.process!=null)job.process.cancel();capture=ClipsUi.Capture.FINALIZING;message="Cancelling recorder…";}
        else{capture=ClipsUi.Capture.FINALIZING;message="Finishing MP4…";job.process.finish(System.nanoTime());}return true;
    }
    public static void render(GameRenderer renderer){ClipsClient c=INSTANCE;RecordJob job=c.record;if(job!=null&&c.capture==ClipsUi.Capture.RECORDING&&!job.stopping&&job.readback!=null)job.readback.render(renderer);}
    @Override public synchronized boolean saveEdit(String id,ClipsState.Edit edit){if(store==null||edit==null)return false;return store.edit(id,edit.copy());}
    @Override public void requestPreview(String id,long millis){
        synchronized(this){var clip=store==null?null:store.clip(id);if(clip==null||millis<0||millis>=clip.durationMs||snapshot().busy())return;requested.set(new PreviewRequest(game,root,id,millis,previewEpoch.get()));}
        schedulePreview();
    }
    private void schedulePreview(){if(previewRunning.compareAndSet(false,true))previews.execute(this::decode);}
    private void decode(){
        try{PreviewRequest request;
            while((request=requested.getAndSet(null))!=null){
                if(request.epoch!=previewEpoch.get())continue;
                if(decoder==null||decodedEpoch!=request.epoch||!decodedId.equals(request.id)||!decoder.alive()){closeDecoder();ClipVideoBundle.file(request.root,request.id);decoder=ClipVideoProcess.preview(request.game,request.root,request.id);decodedId=request.id;decodedEpoch=request.epoch;decoder.awaitReady(Duration.ofSeconds(10));}
                var next=decoder.requestPreview(request.millis).get(10,TimeUnit.SECONDS);if(request.epoch==previewEpoch.get())frame=next;
            }
            if(decodedEpoch!=previewEpoch.get())closeDecoder();
        }catch(IOException|ExecutionException|TimeoutException|RuntimeException failure){closeDecoder();message="This clip preview could not be decoded.";}catch(InterruptedException interrupted){Thread.currentThread().interrupt();closeDecoder();}
        finally{previewRunning.set(false);if(requested.get()!=null)schedulePreview();}
    }
    private void closeDecoder(){if(decoder!=null)decoder.close();decoder=null;decodedId="";decodedEpoch=-1;}
    @Override public ClipsUi.Frame preview(){return frame;}
    @Override public void releasePreview(){previewEpoch.incrementAndGet();requested.set(null);frame=null;if(previewRunning.compareAndSet(false,true))previews.execute(()->{try{closeDecoder();}finally{previewRunning.set(false);if(requested.get()!=null)schedulePreview();}});}
    @Override public synchronized boolean export(String id,ClipsState.Edit edit){
        var clip=store==null?null:store.clip(id);if(clip==null||edit==null||snapshot().busy()||export!=null)return false;
        try{edit=edit.copy();edit.validate(clip.durationMs);ClipVideoBundle.file(root,id);}catch(IOException|RuntimeException invalid){message="That recording is unavailable.";return false;}
        if(!store.edit(id,edit))return false;ExportJob job=new ExportJob(game,root,store,id,edit);export=job;exporting=ClipsUi.Export.RUNNING;progress=0;exported=id;message="Exporting a new MP4. The original is kept.";exports.execute(()->export(job));return true;
    }
    private void export(ExportJob job){
        try(var process=ClipVideoProcess.export(job.game,job.root,job.id,job.destination,job.edit)){
            job.process=process;if(job.cancelled)process.cancel();
            process.onProgress(o->{if(export==job&&o.has("percent")){double value=o.get("percent").getAsDouble();if(Double.isFinite(value))progress=Math.max(0,Math.min(1,value/100));}});
            process.awaitComplete(Duration.ofSeconds(240));
            if(job.cancelled){removeOwned(job.root,job.destination);complete(job,ClipsUi.Export.CANCELLED,"Export cancelled. The original is kept.");return;}
            ClipVideoBundle.file(job.root,job.destination);var previous=job.store.clip(job.id);
            if(previous==null||!job.store.exported(job.id,job.destination,System.currentTimeMillis()))throw new IOException("Export metadata could not be saved");
            if(!previous.exportId.isEmpty())removeOwned(job.root,previous.exportId);complete(job,ClipsUi.Export.DONE,"Edited MP4 saved. Select it on TikTok’s upload page when ready.");
        }catch(IOException|RuntimeException failure){removeOwned(job.root,job.destination);complete(job,job.cancelled?ClipsUi.Export.CANCELLED:ClipsUi.Export.ERROR,job.cancelled?"Export cancelled. The original is kept.":"Export could not finish. The original is kept.");}
    }
    private synchronized void complete(ExportJob job,ClipsUi.Export result,String note){if(export==job){export=null;exporting=result;progress=result==ClipsUi.Export.DONE?1:0;message=note;}}
    @Override public synchronized boolean cancelExport(){var job=export;if(job==null||job.cancelled)return false;job.cancelled=true;if(job.process!=null)job.process.cancel();return true;}
    private static void removeOwned(Path root,String id){try{if(ClipsState.uuid(id))Files.deleteIfExists(ClipVideoBundle.file(root,id));}catch(IOException ignored){}}
    @Override public synchronized boolean delete(String id){
        var clip=store==null?null:store.clip(id);if(clip==null||snapshot().busy()||export!=null)return false;
        releasePreview();if(!store.remove(id))return false;Path folder=root;previews.execute(()->{closeDecoder();removeOwned(folder,clip.id);if(!clip.exportId.isEmpty())removeOwned(folder,clip.exportId);});return true;
    }
    @Override public synchronized String uploadFile(String id,boolean edited){var clip=store==null?null:store.clip(id);if(clip==null||export!=null&&export.id.equals(id))return "";try{return ClipVideoBundle.file(root,edited?clip.exportId:clip.id).toString();}catch(IOException invalid){return "";}}
    public static void overlay(GuiGraphicsExtractor graphics){
        var c=INSTANCE;var job=c.record;if(job==null)return;var state=c.capture;if(state!=ClipsUi.Capture.RECORDING&&state!=ClipsUi.Capture.COUNTDOWN)return;
        String label=state==ClipsUi.Capture.COUNTDOWN?"Clips · "+Math.max(1,(job.countdown-System.nanoTime()+999_999_999L)/1_000_000_000L):"● REC  "+String.format(Locale.ROOT,"%d:%02d",c.snapshot().elapsedMs()/60000,(c.snapshot().elapsedMs()/1000)%60)+" / "+job.seconds+"s";
        graphics.fill(8,8,20+Minecraft.getInstance().font.width(label),29,0xd92b1722);graphics.text(Minecraft.getInstance().font,label,14,15,0xffffd8de,false);
    }
    public static void toggleRecording(){var c=INSTANCE;if(c.snapshot().busy())c.stop();else{var module=ClipsModule.instance;if(module!=null)c.gameAudio(module.audio.v);c.start(module==null?30:module.durationSeconds());}}
    public static void open(){var mc=Minecraft.getInstance();if(mc.player==null)return;PhoneState.setOpen(true);PhoneState.setFocused(true);PhoneOS.get().open("pulse_clips");}
    public static void shutdown(){
        var c=INSTANCE;RecordJob job;ExportJob exporting; synchronized(c){c.shuttingDown=true;c.stop();c.cancelExport();c.releasePreview();job=c.record;exporting=c.export;}
        if(job!=null)try{if(!job.done.await(10,TimeUnit.SECONDS)){job.cancelled=true;if(job.process!=null)job.process.close();}}catch(InterruptedException interrupted){Thread.currentThread().interrupt();}
        if(exporting!=null&&exporting.process!=null)exporting.process.close();ClipVideoProcess preview=c.decoder;if(preview!=null)preview.close();
        c.recordings.shutdown();c.exports.shutdown();c.previews.shutdown();
        for(var executor:List.of(c.recordings,c.exports,c.previews))try{if(!executor.awaitTermination(3,TimeUnit.SECONDS))executor.shutdownNow();}catch(InterruptedException interrupted){Thread.currentThread().interrupt();executor.shutdownNow();}
    }
}
