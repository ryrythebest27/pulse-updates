package ultrafps.pulse.phone.clips;

import java.awt.image.BufferedImage;
import java.util.*;

/** Narrow UI adapter installed once by Pulse's capture coordinator. No filesystem,
 * process, network or Minecraft capture operation is implemented by this facade. */
public final class ClipsUi {
    public enum Capture { IDLE,STARTING,COUNTDOWN,RECORDING,FINALIZING,ERROR }
    public enum Export { IDLE,RUNNING,DONE,CANCELLED,ERROR }
    public record Status(boolean available,Capture capture,long elapsedMs,long maxDurationMs,Export export,double progress,String exportClipId,String message){
        public Status {Objects.requireNonNull(capture);Objects.requireNonNull(export);if(elapsedMs<0||elapsedMs>ClipsState.MAX_DURATION_MS||maxDurationMs<ClipsState.MIN_SELECTION_MS||maxDurationMs>ClipsState.MAX_DURATION_MS||!Double.isFinite(progress)||progress<0||progress>1||exportClipId==null||!exportClipId.isEmpty()&&!ClipsState.uuid(exportClipId)||message==null||message.length()>160||message.codePoints().anyMatch(Character::isISOControl))throw new IllegalArgumentException("Clip service status");}
        public boolean busy(){return capture==Capture.STARTING||capture==Capture.COUNTDOWN||capture==Capture.RECORDING||capture==Capture.FINALIZING;}
    }
    public record Frame(String clipId,long requestedMs,BufferedImage image){public Frame{if(!ClipsState.uuid(clipId)||requestedMs<0||requestedMs>ClipsState.MAX_DURATION_MS||image==null||image.getWidth()<1||image.getHeight()<1||image.getWidth()>1280||image.getHeight()>1280||(long)image.getWidth()*image.getHeight()>921_600)throw new IllegalArgumentException("Clip preview frame");}}
    public interface Service {
        Status snapshot();
        List<ClipsState.Clip> clips();
        boolean start(int maxDurationSeconds);
        boolean stop();
        boolean saveEdit(String id,ClipsState.Edit edit);
        void requestPreview(String id,long positionMs);
        Frame preview();
        boolean export(String id,ClipsState.Edit edit);
        boolean cancelExport();
        boolean delete(String id);
        /** Coordinator resolves only its current account's source/export UUID files.
         * Returns empty when unavailable; this is not a general path/URL resolver. */
        String uploadFile(String clipId,boolean edited);
        void releasePreview();
    }
    private static final Service OFF=new Service(){
        public Status snapshot(){return new Status(false,Capture.IDLE,0,60_000,Export.IDLE,0,"","Local recording service is unavailable.");}
        public List<ClipsState.Clip> clips(){return List.of();}public boolean start(int seconds){return false;}public boolean stop(){return false;}public boolean saveEdit(String id,ClipsState.Edit edit){return false;}public void requestPreview(String id,long ms){}public Frame preview(){return null;}public boolean export(String id,ClipsState.Edit edit){return false;}public boolean cancelExport(){return false;}public boolean delete(String id){return false;}public String uploadFile(String id,boolean edited){return "";}public void releasePreview(){}
    };
    private static volatile Service service=OFF;
    private ClipsUi(){}
    public static void install(Service value){service=Objects.requireNonNull(value);}
    public static Service service(){return service;}
}
