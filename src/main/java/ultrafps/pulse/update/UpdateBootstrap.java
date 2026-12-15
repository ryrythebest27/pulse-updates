package ultrafps.pulse.update;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import ultrafps.pulse.update.core.SafeUpdateFiles;
import java.nio.file.*;
import java.nio.channels.*;

/** Held until JVM exit, including final shutdown hooks and Fabric teardown. */
public final class UpdateBootstrap implements PreLaunchEntrypoint {
    private static FileChannel channel;
    private static FileLock lock;
    private static boolean available;
    public static boolean disabled(){return Boolean.getBoolean("pulse.updates.disabled");}
    public static boolean available(){return available;}
    @Override public void onPreLaunch(){
        if(disabled())return;
        try{
            Path mods=FabricLoader.getInstance().getGameDir().resolve("mods").toRealPath();
            channel=SafeUpdateFiles.lockChannel(mods);lock=channel.lock(0,Long.MAX_VALUE,true);available=true;
        }catch(Exception e){System.out.println("[Pulse Updates] Automatic installation unavailable: runtime lock could not be acquired.");}
    }
}
