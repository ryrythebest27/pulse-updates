package ultrafps.pulse.phone.apps;

import com.google.gson.*;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Versioned saves with bounded reads, atomic replacement and recoverable backups. */
public final class LocalSaveFile<T> {
    public static final int MAX_BYTES=16*1024*1024;
    private static final Gson JSON=new Gson();
    private final Path file;
    private final Class<T> type;
    private final Supplier<T> fresh;
    private final Consumer<T> validate;
    private final int maxSchema;
    private boolean blocked,recovered,importArchived;
    private String status="";
    private Exception failure;
    public LocalSaveFile(Path file,Class<T> type,Supplier<T> fresh,Consumer<T> validate){this(file,type,fresh,validate,1);}
    public LocalSaveFile(Path file,Class<T> type,Supplier<T> fresh,Consumer<T> validate,int maxSchema){if(maxSchema<1||maxSchema>100)throw new IllegalArgumentException("Invalid supported save version");this.file=file;this.type=type;this.fresh=fresh;this.validate=validate;this.maxSchema=maxSchema;}
    public boolean blocked(){return blocked;}
    public String status(){return status;}
    public Exception lastFailure(){return failure;}
    private Path sibling(String suffix){return file.resolveSibling(file.getFileName()+suffix);}
    private static final class FutureSchema extends IOException {}
    private T read(Path candidate)throws IOException {
        if(Files.isSymbolicLink(candidate))throw new IOException("A save file cannot be a symbolic link");
        if(Files.size(candidate)>MAX_BYTES)throw new IOException("Save exceeds size limit");
        byte[] bytes;try(var in=Files.newInputStream(candidate)){bytes=in.readNBytes(MAX_BYTES+1);}
        if(bytes.length>MAX_BYTES)throw new IOException("Save exceeds size limit");
        JsonElement parsed=JsonParser.parseString(BoundedJson.check(StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString()));
        if(!parsed.isJsonObject())throw new IOException("Save must be an object");
        JsonObject root=parsed.getAsJsonObject();
        if(root.has("schema")){
            JsonElement schema=root.get("schema");
            if(!schema.isJsonPrimitive()||!schema.getAsJsonPrimitive().isNumber())throw new IOException("Invalid save version");
            int version;try{version=schema.getAsBigDecimal().intValueExact();}catch(ArithmeticException invalid){throw new IOException("Invalid save version");}
            if(version<1)throw new IOException("Invalid save version");if(version>maxSchema)throw new FutureSchema();
        }
        T value=JSON.fromJson(root,type);if(value==null)throw new IOException("Empty save");validate.accept(value);return value;
    }
    public T load(){
        blocked=false;recovered=false;status="";boolean exists=false;
        for(Path candidate:new Path[]{file,sibling(".bak")}){
            if(!Files.exists(candidate,LinkOption.NOFOLLOW_LINKS))continue;exists=true;
            try{T value=read(candidate);recovered=!candidate.equals(file);if(recovered)status="Recovered your game progress from its backup";return value;}
            catch(FutureSchema newer){blocked=true;status="This save belongs to a newer Pulse version; your file is protected";return fresh.get();}
            catch(Exception unreadable){/* Try the last successful backup before protecting both files. */}
        }
        if(exists){blocked=true;status="Game save could not be loaded; your files are protected";}
        return fresh.get();
    }
    private static void move(Path from,Path to)throws IOException {
        retry(()->{try{Files.move(from,to,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
        catch(AtomicMoveNotSupportedException unsupported){Files.move(from,to,StandardCopyOption.REPLACE_EXISTING);}return null;});
    }
    @FunctionalInterface private interface DiskAction<T>{T run()throws IOException;}
    private static <T>T retry(DiskAction<T> action)throws IOException {
        // Windows scanners and sync tools can briefly hold the destination without delete sharing.
        // Keep acknowledgement transactional; a lasting lock still fails with the old save intact.
        for(int attempt=0;;attempt++)try{return action.run();}
        catch(AccessDeniedException busy){
            if(attempt>=5)throw busy;
            try{Thread.sleep(15L<<attempt);}catch(InterruptedException stop){Thread.currentThread().interrupt();busy.addSuppressed(stop);throw busy;}
        }
    }
    public boolean save(T value){
        if(blocked)return false;Path temp=sibling(".tmp"),backupTemp=sibling(".bak.tmp");
        try{
            validate.accept(value);byte[] bytes=JSON.toJson(value).getBytes(StandardCharsets.UTF_8);
            if(bytes.length>MAX_BYTES)throw new IOException("Save exceeds size limit");
            Files.createDirectories(file.toAbsolutePath().getParent());
            try(FileChannel channel=retry(()->FileChannel.open(temp,StandardOpenOption.CREATE,StandardOpenOption.TRUNCATE_EXISTING,StandardOpenOption.WRITE,LinkOption.NOFOLLOW_LINKS))){
                ByteBuffer buffer=ByteBuffer.wrap(bytes);while(buffer.hasRemaining())channel.write(buffer);channel.force(true);
            }
            if(Files.exists(file)){
                if(recovered){if(!importArchived){Path archive=sibling(".unreadable-"+UUID.randomUUID());retry(()->Files.copy(file,archive));}}
                else{retry(()->Files.copy(file,backupTemp,StandardCopyOption.REPLACE_EXISTING));move(backupTemp,sibling(".bak"));}
            }
            move(temp,file);recovered=false;status="";failure=null;return true;
        }catch(Exception failed){failure=failed;status="Game save failed; your previous save is kept";return false;}
    }
    /** Called only after the user confirms a valid import; unreadable originals stay recoverable. */
    public boolean restore(T value){
        if(!blocked)return save(value);
        boolean previousRecovered=recovered;
        try{
            validate.accept(value);if(JSON.toJson(value).getBytes(StandardCharsets.UTF_8).length>MAX_BYTES)throw new IOException("Imported save exceeds size limit");
            Path archive=sibling(".before-import-"+UUID.randomUUID());Files.createDirectories(archive);
            for(Path original:new Path[]{file,sibling(".bak")})if(Files.exists(original,LinkOption.NOFOLLOW_LINKS)){
                if(Files.isSymbolicLink(original)||!Files.isRegularFile(original)||Files.size(original)>MAX_BYTES*4L)throw new IOException("Original save needs manual recovery");
                Files.copy(original,archive.resolve(original.getFileName()),StandardCopyOption.COPY_ATTRIBUTES);
            }
            blocked=false;recovered=true;importArchived=true;
            if(save(value)){status="Progress restored; original files were archived";return true;}
        }catch(Exception failed){failure=failed;status="Import failed; your original save files are protected";}
        finally{importArchived=false;}
        blocked=true;recovered=previousRecovered;return false;
    }
}
