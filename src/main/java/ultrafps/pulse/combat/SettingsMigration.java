package ultrafps.pulse.combat;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import ultrafps.pulse.Pulse;
/** Separate the movement Speed settings from the original Speed HUD's legacy ID. */
public final class SettingsMigration {
    private SettingsMigration(){}
    public static void migrate(Path file){
        if(!Files.isRegularFile(file))return;
        try(var reader=Files.newBufferedReader(file)){
            Properties p=new Properties();p.load(reader);
            if(p.containsKey("movespeed.enabled")||!p.containsKey("speed.rate"))return;
            MovementModules.speed.enabled=Boolean.parseBoolean(p.getProperty("speed.enabled","false"));
            String key=p.getProperty("speed.key");if(key!=null)MovementModules.speed.key.load(key);
            for(var setting:MovementModules.speed.settings){String value=p.getProperty("speed."+setting.id);if(value!=null)setting.load(value);}
            Pulse.markDirty();
        }catch(Exception e){Pulse.LOG.warn("Could not migrate legacy movement Speed settings",e);}
    }
}
