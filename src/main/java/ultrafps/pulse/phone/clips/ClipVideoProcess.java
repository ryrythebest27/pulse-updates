package ultrafps.pulse.phone.clips;

import com.google.gson.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;
import ultrafps.pulse.update.core.StrictJson;

/** One bounded local encoder/decoder operation, with no network, desktop capture, or shell. */
public final class ClipVideoProcess implements AutoCloseable {
    public record Media(String id,int width,int height,int fps,long durationUs,int frames,boolean audio){
        public long millis(){return Math.min(120_000,(durationUs+999)/1000);}
    }
    private static final Set<String> ENV=Set.of("SYSTEMROOT","SYSTEMDRIVE","WINDIR","TEMP","TMP","LOCALAPPDATA","APPDATA","USERPROFILE","USERNAME","USERDOMAIN","HOMEDRIVE","HOMEPATH","PATH","PROGRAMFILES","PROGRAMFILES(X86)","PROGRAMW6432","COMMONPROGRAMFILES","COMMONPROGRAMFILES(X86)","COMMONPROGRAMW6432","PROGRAMDATA","ALLUSERSPROFILE","PUBLIC","COMSPEC","NUMBER_OF_PROCESSORS","PROCESSOR_ARCHITECTURE","SESSIONNAME","OS");
    private final Process process;
    private final DataOutputStream output;
    private final Object writes=new Object(),previews=new Object();
    private final String mode,id;
    private final CompletableFuture<JsonObject> ready=new CompletableFuture<>(),done=new CompletableFuture<>();
    private volatile boolean closed;
    private volatile Consumer<JsonObject> progress=o->{};
    private CompletableFuture<ClipsUi.Frame> preview;
    private long requestedMs;
    private BufferedImage pendingImage;
    private Pump pump;
    private ClipVideoProcess(Path executable,List<String> args,String mode,String id)throws IOException{
        if(!ClipsState.uuid(id))throw new IOException("Video job identifier");this.mode=mode;this.id=id;
        var command=new ArrayList<String>();command.add(executable.toString());command.addAll(args);
        var builder=new ProcessBuilder(command).directory(executable.getParent().toFile()).redirectError(ProcessBuilder.Redirect.DISCARD);
        builder.environment().entrySet().removeIf(e->!ENV.contains(e.getKey().toUpperCase(Locale.ROOT)));
        process=builder.start();output=new DataOutputStream(new BufferedOutputStream(process.getOutputStream(),65536));
        var reader=new Thread(this::read,"Pulse clip replies");reader.setDaemon(true);reader.start();
    }
    private static Path root(Path root)throws IOException{Path real=root.toRealPath();if(!real.equals(root.toAbsolutePath().normalize())||Files.isSymbolicLink(root))throw new IOException("Clip job root changed");return real;}
    public static ClipVideoProcess record(Path game,Path root,String id,int width,int height,int limitSeconds,boolean audio)throws IOException{
        if(!Set.of(15,30,60,120).contains(limitSeconds))throw new IOException("Clip recording limit");
        Path folder=root(root);var p=new ClipVideoProcess(ClipVideoBundle.extract(game),List.of("record",folder.toString(),id,Integer.toString(width),Integer.toString(height),"30",audio?"game":"none",audio?Long.toString(ProcessHandle.current().pid()):"0"),"record",id);
        p.pump=p.new Pump(width,height,limitSeconds*1_000_000L);p.pump.start();return p;
    }
    public static ClipVideoProcess preview(Path game,Path root,String id)throws IOException{return new ClipVideoProcess(ClipVideoBundle.extract(game),List.of("preview-stream",root(root).toString(),id),"preview-stream",id);}
    public static ClipVideoProcess export(Path game,Path root,String id,String exported,ClipsState.Edit edit)throws IOException{
        if(!ClipsState.uuid(id)||!ClipsState.uuid(exported)||id.equals(exported)||edit==null)throw new IOException("Clip export identifier");
        edit.validate(120_000);String aspect=switch(edit.aspect){case ORIGINAL->"original";case CROP_9_16->"crop9x16";case FIT_9_16->"fit9x16";};
        return new ClipVideoProcess(ClipVideoBundle.extract(game),List.of("export",root(root).toString(),id,exported,Long.toString(edit.startMs),Long.toString(edit.endMs),aspect),"export",exported);
    }
    public void onProgress(Consumer<JsonObject> callback){progress=Objects.requireNonNull(callback);}
    public JsonObject awaitReady(Duration timeout)throws IOException{return waitFor(ready,timeout);}
    public boolean alive(){return !closed&&process.isAlive();}
    public long startNanos(){return pump==null?0:Math.max(0,pump.zero);}
    public int submitted(){return pump==null?0:pump.submitted;}
    public boolean reachedLimit(){return pump!=null&&pump.limitReached;}
    public boolean offer(ClipReadback.Frame frame){return pump!=null&&pump.offer(frame);}
    public void finish(long atNanos){if(pump!=null)pump.finish(atNanos);}
    public Media awaitComplete(Duration timeout)throws IOException{
        JsonObject result=waitFor(done,timeout);
        try{if(!process.waitFor(4,TimeUnit.SECONDS)||process.exitValue()!=0)throw new IOException("Video operation did not exit cleanly");}catch(InterruptedException interrupted){Thread.currentThread().interrupt();throw new IOException("Video wait interrupted",interrupted);}
        if(!StrictJson.text(result,"state",12).equals("complete"))throw new IOException("Video operation failed: "+StrictJson.text(result,"code",64));
        return metadata(result,id);
    }
    private static <T>T waitFor(CompletableFuture<T> future,Duration timeout)throws IOException{
        try{return future.get(timeout.toMillis(),TimeUnit.MILLISECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();throw new IOException("Video operation interrupted",e);}catch(ExecutionException|TimeoutException e){throw new IOException("Video operation unavailable or timed out",e);}
    }
    public CompletableFuture<ClipsUi.Frame> requestPreview(long millis)throws IOException{
        if(!mode.equals("preview-stream")||millis<0||millis>=120_000||closed)throw new IOException("Preview request");
        synchronized(previews){if(preview!=null&&!preview.isDone())throw new IOException("Overlapping preview request");preview=new CompletableFuture<>();requestedMs=millis;pendingImage=null;
            try{synchronized(writes){ClipVideoWire.seek(output,millis);}}catch(IOException failure){preview.completeExceptionally(failure);throw failure;}return preview;}
    }
    private void read(){
        try(var in=new DataInputStream(new BufferedInputStream(process.getInputStream(),65536))){
            while(!closed){var packet=ClipVideoWire.read(in);
                if(packet.image()!=null){synchronized(previews){if(!mode.equals("preview-stream")||preview==null||preview.isDone()||pendingImage!=null)throw new IOException("Unexpected preview image");pendingImage=packet.image();}continue;}
                JsonObject o=packet.json();String state=StrictJson.text(o,"state",12),code=StrictJson.text(o,"code",64);
                if(state.equals("error")){var failure=new IOException("Video operation failed: "+code);ready.completeExceptionally(failure);done.completeExceptionally(failure);synchronized(previews){if(preview!=null)preview.completeExceptionally(failure);}return;}
                if(state.equals("ready")){ready.complete(o.deepCopy());continue;}
                if(state.equals("progress")){progress.accept(o.deepCopy());continue;}
                if(state.equals("complete")&&mode.equals("preview-stream")&&code.equals("preview")){
                    synchronized(previews){if(preview==null||preview.isDone()||pendingImage==null||!id.equals(StrictJson.text(o,"id",36))||StrictJson.integer(o,"requestedMs",0,119999)!=requestedMs)throw new IOException("Preview reply identity");StrictJson.integer(o,"timestampUs",0,120_000_000);preview.complete(new ClipsUi.Frame(id,requestedMs,pendingImage));pendingImage=null;}continue;
                }
                if(state.equals("complete")){metadata(o,id);done.complete(o.deepCopy());return;}
                throw new IOException("Unexpected video reply");
            }
        }catch(IOException|RuntimeException failure){if(!closed){ready.completeExceptionally(failure);done.completeExceptionally(failure);synchronized(previews){if(preview!=null)preview.completeExceptionally(failure);}}}
    }
    public static Media metadata(JsonObject o,String expected)throws IOException{
        String id=StrictJson.text(o,"id",36);if(!id.equals(expected)||!ClipsState.uuid(id)||!StrictJson.text(o,"codec",12).equals("h264"))throw new IOException("Video metadata identity");
        int width=(int)StrictJson.integer(o,"width",16,1280),height=(int)StrictJson.integer(o,"height",16,1280),fps=(int)StrictJson.integer(o,"fps",1,30);
        if((width&1)!=0||(height&1)!=0||(long)width*height>921600)throw new IOException("Video metadata dimensions");
        long duration=StrictJson.integer(o,"durationUs",100_000,120_000_000);int frames=o.has("frames")?(int)StrictJson.integer(o,"frames",1,3600):0;
        return new Media(id,width,height,fps,duration,frames,ClipVideoWire.bool(o,"audio"));
    }
    public void cancel(){
        if(pump!=null){pump.cancel();return;}try{synchronized(writes){if(!closed&&process.isAlive())ClipVideoWire.cancel(output);}}catch(IOException ignored){}
    }
    private final class Pump extends Thread {
        final int width,height;final long maximum;final ArrayBlockingQueue<ClipReadback.Frame> queue=new ArrayBlockingQueue<>(2);
        volatile long zero=-1,finishAt;volatile int submitted;volatile boolean finish,cancel,limitReached;
        Pump(int w,int h,long maximum){super("Pulse clip frame writer");width=w;height=h;this.maximum=maximum;setDaemon(true);}
        synchronized boolean offer(ClipReadback.Frame frame){
            if(closed||finish||cancel||frame==null||submitted>=3600){if(submitted>=3600)limitReached=true;return false;}
            long base=zero<0?frame.nanos:zero,us=Math.max(0,(frame.nanos-base)/1000);
            if(us>=maximum){limitReached=true;return false;}if(!queue.offer(frame))return false;if(zero<0)zero=base;submitted++;return true;
        }
        synchronized void finish(long at){if(finish||cancel)return;finishAt=at;finish=true;}
        synchronized void cancel(){cancel=true;}
        @Override public void run(){long last=-1;
            try{
                while(!closed){if(cancel){synchronized(writes){ClipVideoWire.cancel(output);}return;}
                    ClipReadback.Frame frame=queue.poll(20,TimeUnit.MILLISECONDS);
                    if(frame!=null){try{long us=Math.max(0,(frame.nanos-zero)/1000);if(us<=last)throw new IOException("Clip frame order");synchronized(writes){ClipVideoWire.frame(output,us,frame.bgra,width,height);}last=us;}finally{frame.release();}continue;}
                    if(finish){synchronized(writes){if(last<0)ClipVideoWire.cancel(output);else ClipVideoWire.finish(output,Math.max(100_000,Math.max(last+1,Math.min(maximum,(finishAt-zero)/1000))));}return;}
                }
            }catch(IOException|InterruptedException failure){if(failure instanceof InterruptedException)Thread.currentThread().interrupt();ready.completeExceptionally(failure);done.completeExceptionally(failure);process.destroy();}
            finally{ClipReadback.Frame frame;while((frame=queue.poll())!=null)frame.release();}
        }
    }
    @Override public void close(){
        if(closed)return;cancel();
        try{if(!process.waitFor(1200,TimeUnit.MILLISECONDS))process.destroy();if(!process.waitFor(500,TimeUnit.MILLISECONDS))process.destroyForcibly();}catch(InterruptedException e){Thread.currentThread().interrupt();process.destroyForcibly();}
        closed=true;try{output.close();}catch(IOException ignored){}if(pump!=null)pump.interrupt();synchronized(previews){if(preview!=null&&!preview.isDone())preview.completeExceptionally(new IOException("Preview closed"));}
    }
}
