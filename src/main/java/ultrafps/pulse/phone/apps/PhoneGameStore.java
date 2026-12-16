package ultrafps.pulse.phone.apps;
import java.nio.file.Path;import java.util.*;import com.google.gson.Gson;import net.minecraft.client.Minecraft;import net.fabricmc.loader.api.FabricLoader;
public final class PhoneGameStore {
    private static final Gson JSON=new Gson();private static UUID account;private static LocalSaveFile<PhoneGameState> disk;private static PhoneGameState state;private static long lastSave;public static boolean blocked;public static String status="";
    private PhoneGameStore(){}
    public static synchronized PhoneGameState get(){UUID who=Minecraft.getInstance().getUser().getProfileId();if(state!=null&&who.equals(account))return state;if(state!=null)save();account=who;
        Path path=FabricLoader.getInstance().getConfigDir().resolve("pulse-phone").resolve(who+".json");
        disk=new LocalSaveFile<>(path,PhoneGameState.class,PhoneGameState::new,PhoneGameState::validate,PhoneGameState.SCHEMA);state=disk.load();blocked=disk.blocked();status=disk.status();lastSave=System.currentTimeMillis();return state;
    }
    public static synchronized boolean save(){if(state==null||disk==null||blocked)return false;boolean ok=disk.save(state);status=disk.status();if(ok)lastSave=System.currentTimeMillis();else ultrafps.pulse.Pulse.LOG.warn(status,disk.lastFailure());return ok;}
    public static void tick(){get();if(System.currentTimeMillis()-lastSave>10000)save();}
    /** Persist local mutations before sending peer acknowledgments or showing rewards. */
    public static synchronized <T> T transaction(java.util.function.Function<PhoneGameState,T> change){
        PhoneGameState current=get();if(blocked)return null;
        String before=JSON.toJson(current);
        try{T result=change.apply(current);if(result==null||Boolean.FALSE.equals(result)){state=JSON.fromJson(before,PhoneGameState.class);return result;}if(save())return result;}
        catch(Exception problem){ultrafps.pulse.Pulse.LOG.warn("Phone game transaction was rolled back",problem);}
        state=JSON.fromJson(before,PhoneGameState.class);return null;
    }
    public static boolean reward(String ref,long amount,String label){return Boolean.TRUE.equals(transaction(s->s.wallet.reward(ref,amount,label)));}
    public static synchronized boolean restore(PhoneGameState incoming){
        get();
        try{incoming.validate();if(!disk.restore(incoming)){status=disk.status();ultrafps.pulse.Pulse.LOG.warn(status,disk.lastFailure());return false;}state=incoming;blocked=disk.blocked();lastSave=System.currentTimeMillis();status="Progress restored and saved";return true;}
        catch(Exception invalid){status="Save code was rejected; your current progress is kept";ultrafps.pulse.Pulse.LOG.warn(status,invalid);return false;}
    }
}
