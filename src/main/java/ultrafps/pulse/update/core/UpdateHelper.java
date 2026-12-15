package ultrafps.pulse.update.core;

import java.io.*;
import java.nio.channels.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

/** Standalone helper: no Fabric, Minecraft, account data, relaunch or network access. */
public final class UpdateHelper {
    public static void main(String[] args){
        if(args.length!=2)return;
        Path stage=null;
        try{
            Path planFile=Path.of(args[0]).toAbsolutePath().normalize();
            stage=SafeUpdateFiles.directory(planFile.getParent());
            if(!planFile.equals(SafeUpdateFiles.child(stage,"plan.json")))throw new IOException("Unexpected plan file");
            UpdatePlan plan=UpdatePlan.read(planFile,args[1]);
            SignedRelease release=SignedRelease.verify(plan.manifest(),TrustedReleaseKey.get());
            release.checkJar(SafeUpdateFiles.child(stage,"payload.jar"));
            try(var channel=SafeUpdateFiles.lockChannel(plan.mods())){
                while(System.currentTimeMillis()<plan.expires()){
                    if(Files.exists(SafeUpdateFiles.child(stage,"cancel"),LinkOption.NOFOLLOW_LINKS)){status(stage,"CANCELLED");return;}
                    if(ProcessHandle.of(plan.processId()).map(ProcessHandle::isAlive).orElse(false)){Thread.sleep(1000);continue;}
                    FileLock lock=channel.tryLock();
                    if(lock==null){Thread.sleep(1000);continue;}
                    try(lock){
                        // Check the exact signed plan and cancellation again under the lock.
                        UpdatePlan.read(planFile,args[1]);
                        if(Files.exists(SafeUpdateFiles.child(stage,"cancel"),LinkOption.NOFOLLOW_LINKS)){status(stage,"CANCELLED");return;}
                        SafeUpdateFiles.apply(plan.mods(),stage,plan.oldName(),plan.oldHash(),release);
                        status(stage,"INSTALLED "+release.version());return;
                    }
                }
                status(stage,"EXPIRED: close Minecraft before staging another update");
            }
        }catch(Exception e){if(stage!=null)status(stage,"FAILED: "+safeError(e));}
    }
    private static String safeError(Exception e){
        // No filesystem paths, launch arguments, environment variables or account data in logs.
        if(e instanceof java.security.SignatureException)return "release signature rejected";
        if(e instanceof java.nio.file.AccessDeniedException)return "file is in use or not writable; previous JAR preserved";
        return e.getClass().getSimpleName()+"; inspect the update or retry manually";
    }
    private static void status(Path stage,String value){try{Path file=SafeUpdateFiles.child(stage,"result.txt");if(!Files.exists(file,LinkOption.NOFOLLOW_LINKS))SafeUpdateFiles.create(file,value.getBytes(StandardCharsets.UTF_8));}catch(IOException ignored){}}
}
