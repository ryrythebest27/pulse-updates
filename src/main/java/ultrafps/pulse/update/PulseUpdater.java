package ultrafps.pulse.update;

import ultrafps.pulse.update.core.*;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.*;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** Background preparation, with a small isolated installer spawned only on clean exit. */
public final class PulseUpdater {
    private static final ExecutorService WORK=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"Pulse signed updates");t.setDaemon(true);return t;});
    private static final Object GUARD=new Object();
    private static volatile String status="Starting";
    private static volatile boolean busy;
    private static volatile SignedRelease offered;
    private static volatile byte[] envelope;
    private static Ready ready;
    private static long epoch,firstTick,nextCheck;
    private static boolean lastAuto;
    private record Ready(Path stage,Path mods,Path installed,String oldHash,SignedRelease release,byte[] manifest){}
    private PulseUpdater(){}
    private static String current(){return FabricLoader.getInstance().getModContainer("pulse").orElseThrow().getMetadata().getVersion().getFriendlyString();}
    public static String status(){return status;}
    public static boolean queued(){synchronized(GUARD){return ready!=null;}}
    public static void register(){
        if(UpdateBootstrap.disabled()){status="Disabled for this test session";return;}
        status=current()+" · ready";lastAuto=UpdatesModule.instance.automatic.v;
        WORK.execute(PulseUpdater::cleanOldStages);
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            long now=System.currentTimeMillis();if(firstTick==0){firstTick=now;nextCheck=now+10_000;}
            boolean auto=UpdatesModule.instance.automatic.v;
            if(lastAuto&&!auto)cancel();lastAuto=auto;
            if(auto&&now>=nextCheck){nextCheck=now+6*60*60_000L;check(true);}
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc->installOnExit());
    }
    public static void check(boolean automatic){
        if(UpdateBootstrap.disabled())return;
        final long ticket;
        synchronized(GUARD){if(busy||ready!=null)return;busy=true;ticket=epoch;status="Checking signed releases";}
        WORK.execute(()->{
            try{
                byte[] bytes=ReleaseDownload.manifest();SignedRelease release=SignedRelease.verify(bytes,TrustedReleaseKey.get());
                boolean newer=new ReleaseVersion(release.version()).compareTo(new ReleaseVersion(current()))>0;
                synchronized(GUARD){if(ticket!=epoch)return;offered=newer?release:null;envelope=newer?bytes:null;status=newer?release.version()+" available":current()+" · up to date";}
                if(newer&&automatic&&UpdatesModule.instance.automatic.v)stage(ticket,release,bytes);
            }catch(FileNotFoundException e){setStatus(ticket,"No public release yet · "+current());}
            catch(Exception e){setStatus(ticket,"Update check unavailable · current version kept");}
            finally{synchronized(GUARD){busy=false;}}
        });
    }
    public static void download(){
        if(UpdateBootstrap.disabled())return;
        final long ticket;final SignedRelease release;final byte[] bytes;
        synchronized(GUARD){if(busy||ready!=null)return;if(offered==null){status="Use Check for updates first";return;}busy=true;ticket=epoch;release=offered;bytes=envelope;}
        WORK.execute(()->{try{stage(ticket,release,bytes);}catch(Exception e){setStatus(ticket,"Download rejected or unavailable · current JAR kept");}finally{synchronized(GUARD){busy=false;}}});
    }
    private static void stage(long ticket,SignedRelease release,byte[] bytes)throws Exception {
        if(!UpdateBootstrap.available())throw new IOException("Runtime lock unavailable");
        Path game=FabricLoader.getInstance().getGameDir().toRealPath(),mods=game.resolve("mods").toRealPath();
        var origins=FabricLoader.getInstance().getModContainer("pulse").orElseThrow().getOrigin().getPaths();
        if(origins.size()!=1)throw new IOException("Development or multi-path Pulse is not auto-updatable");
        Path installed=origins.getFirst().toRealPath();
        if(!installed.getParent().equals(mods)||!installed.getFileName().toString().endsWith(".jar"))throw new IOException("Pulse is outside the instance mods directory");
        SignedRelease.jarVersion(installed,current());String oldHash=SignedRelease.hash(installed);
        Path updates=SafeUpdateFiles.directory(game.resolve(".pulse-updates"));
        Path stage=SafeUpdateFiles.directory(SafeUpdateFiles.child(updates,UUID.randomUUID().toString()));
        boolean accepted=false;
        try{
        setStatus(ticket,"Downloading "+release.version());
        ReleaseDownload.asset(release,SafeUpdateFiles.child(stage,"payload.jar"));
        try(var in=PulseUpdater.class.getResourceAsStream("/assets/pulse/update/helper.jar")){
            if(in==null)throw new IOException("Missing isolated updater");byte[] helper=in.readNBytes(2*1024*1024+1);if(helper.length>2*1024*1024)throw new IOException("Helper exceeds limit");
            SafeUpdateFiles.create(SafeUpdateFiles.child(stage,"helper.jar"),helper);
        }
        try(var in=PulseUpdater.class.getResourceAsStream("/assets/pulse/update/helper.sha256")){
            if(in==null||!SignedRelease.hash(SafeUpdateFiles.child(stage,"helper.jar")).equals(new String(in.readNBytes(65),StandardCharsets.US_ASCII)))throw new IOException("Isolated helper hash mismatch");
        }
        synchronized(GUARD){if(ticket!=epoch)return;ready=new Ready(stage,mods,installed,oldHash,release,bytes);accepted=true;status=release.version()+" · installs after Minecraft closes";}
        Minecraft.getInstance().execute(()->{var mc=Minecraft.getInstance();if(mc.player!=null)mc.gui.hud.getChat().addClientSystemMessage(Component.literal("Pulse "+release.version()+" is ready. It will install after Minecraft closes. Cancel in Updates."));});
        }finally{if(!accepted)try{SafeUpdateFiles.discardStage(updates,stage);}catch(IOException ignored){}}
    }
    public static void cancel(){
        Ready prior;synchronized(GUARD){epoch++;prior=ready;ready=null;status="Queued update cancelled · "+current();}
        if(prior!=null)WORK.execute(()->{try{SafeUpdateFiles.discardStage(prior.stage.getParent(),prior.stage);}catch(IOException ignored){}});
    }
    private static void cleanOldStages(){
        try{
            Path game=FabricLoader.getInstance().getGameDir().toRealPath(),updates=game.resolve(".pulse-updates");
            if(!Files.exists(updates,LinkOption.NOFOLLOW_LINKS))return;updates=SafeUpdateFiles.directory(updates);
            java.util.List<Path> stages;try(var list=Files.list(updates)){stages=list.limit(512).toList();}
            for(Path stage:stages){
                if(Files.isSymbolicLink(stage)||!Files.isDirectory(stage,LinkOption.NOFOLLOW_LINKS))continue;
                long age=System.currentTimeMillis()-Files.getLastModifiedTime(stage,LinkOption.NOFOLLOW_LINKS).toMillis();
                if(age>6*60*60_000L||Files.isRegularFile(stage.resolve("result.txt"),LinkOption.NOFOLLOW_LINKS))try{SafeUpdateFiles.discardStage(updates,stage);}catch(IOException ignored){}
            }
        }catch(IOException ignored){}
    }
    private static void setStatus(long ticket,String value){synchronized(GUARD){if(ticket==epoch)status=value;}}
    private static void installOnExit(){
        Ready r;synchronized(GUARD){epoch++;r=ready;ready=null;}
        if(r==null)return;
        try{
            r.release.checkJar(SafeUpdateFiles.child(r.stage,"payload.jar"));
            if(!SignedRelease.hash(r.installed).equals(r.oldHash))throw new IOException("Installed JAR changed");
            UpdatePlan plan=new UpdatePlan(r.mods,r.installed.getFileName().toString(),r.oldHash,ProcessHandle.current().pid(),System.currentTimeMillis()+15*60_000L,r.manifest);
            Path file=SafeUpdateFiles.child(r.stage,"plan.json");SafeUpdateFiles.create(file,plan.bytes());
            Path java=Path.of(System.getProperty("java.home"),"bin",System.getProperty("os.name").startsWith("Windows")?"javaw.exe":"java").toRealPath();
            new ProcessBuilder(java.toString(),"-jar",SafeUpdateFiles.child(r.stage,"helper.jar").toString(),file.toString(),SignedRelease.hash(file))
                .directory(r.stage.toFile()).redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        }catch(Exception e){System.out.println("[Pulse Updates] Installation was not started; current JAR preserved.");}
    }
}
