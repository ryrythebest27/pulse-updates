package ultrafps.pulse.ascension;
import java.nio.file.*;import java.nio.charset.StandardCharsets;import com.google.gson.Gson;
public final class AscensionStore {
 public static final Gson JSON=new Gson();
 public static AscensionState load(Path file)throws java.io.IOException{
  boolean found=false;Exception failure=null;
  for(Path candidate:new Path[]{file,file.resolveSibling(file.getFileName()+".bak")})if(Files.isRegularFile(candidate)){
   found=true;
   try{if(Files.size(candidate)>2000000)throw new java.io.IOException("Profile is too large");AscensionState s=JSON.fromJson(Files.readString(candidate),AscensionState.class);
    if(s==null)throw new java.io.IOException("Empty profile");
    if(s.schema!=1||s.grove!=null&&s.grove.version!=1)throw new UnsupportedProfile("This profile needs a different client version; its files are protected");
    if(s.grove!=null)s.grove.restoreLevels();s.sanitize();return s;
   }catch(UnsupportedProfile unsupported){throw unsupported;}catch(Exception error){failure=error;}
  }
  if(found)throw new java.io.IOException("No readable profile or backup; the original files are protected",failure);
  return new AscensionState();
 }
 public static final class UnsupportedProfile extends java.io.IOException{public UnsupportedProfile(String message){super(message);}}
 public static synchronized void save(Path file,AscensionState state)throws java.io.IOException{
  state.sanitize();state.savedAt=System.currentTimeMillis();Files.createDirectories(file.getParent());
  Path tmp=file.resolveSibling(file.getFileName()+".tmp");String data=JSON.toJson(state);
  retry(()->Files.writeString(tmp,data,StandardCharsets.UTF_8));
  if(Files.exists(file))retry(()->Files.copy(file,file.resolveSibling(file.getFileName()+".bak"),StandardCopyOption.REPLACE_EXISTING));
  retry(()->{try{Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);}});
 }
 @FunctionalInterface private interface FileAction {void run()throws java.io.IOException;}
 private static void retry(FileAction action)throws java.io.IOException{
  for(int attempt=0;;attempt++)try{action.run();return;}catch(AccessDeniedException locked){
   // Windows scanners and sync tools can briefly open a file just after a save.
   // Keep the existing primary and staged replacement intact while retrying.
   if(attempt>=4)throw locked;
   try{Thread.sleep(40L*(attempt+1));}catch(InterruptedException interrupted){Thread.currentThread().interrupt();throw new java.io.IOException("Save interrupted while waiting for a file lock",interrupted);}
  }
 }
}
