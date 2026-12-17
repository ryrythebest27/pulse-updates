package ultrafps.pulse.phone.clips;

import java.nio.file.*;
import java.util.*;
import java.util.function.Function;
import ultrafps.pulse.phone.apps.LocalSaveFile;

/** The root capture coordinator supplies its fixed local clips directory. Metadata
 * has a separate atomic save and never enters phone game backup/import codes. */
public final class ClipsStore {
    private final LocalSaveFile<ClipsState> disk;
    private ClipsState state;
    public ClipsStore(Path fixedDirectory){Objects.requireNonNull(fixedDirectory);Path root=fixedDirectory.toAbsolutePath().normalize();disk=new LocalSaveFile<>(root.resolve("library.json"),ClipsState.class,ClipsState::new,ClipsState::validate,ClipsState.SCHEMA);state=disk.load();}
    public synchronized boolean blocked(){return disk.blocked();}
    public synchronized String status(){return disk.status();}
    public synchronized List<ClipsState.Clip> clips(){return state.snapshot();}
    public synchronized ClipsState.Clip clip(String id){var c=state.find(id);return c==null?null:c.copy();}
    private synchronized boolean commit(Function<ClipsState,Boolean> mutation){
        if(disk.blocked())return false;var next=new ClipsState();for(var c:state.clips)next.clips.add(c.copy());
        try{if(!Boolean.TRUE.equals(mutation.apply(next)))return false;next.validate();if(!disk.save(next))return false;state=next;return true;}catch(RuntimeException invalid){return false;}
    }
    public boolean add(ClipsState.Clip clip){return commit(s->{s.add(clip);return true;});}
    public boolean edit(String id,ClipsState.Edit edit){return commit(s->s.edit(id,edit));}
    public boolean remove(String id){return commit(s->s.remove(id));}
    public boolean exported(String id,String exportId,long now){return commit(s->{var c=s.find(id);if(c==null||!ClipsState.uuid(exportId)||now<=0||now>ClipsState.MAX_TIME)return false;c.exportId=exportId;c.exportedAt=now;return true;});}
}
