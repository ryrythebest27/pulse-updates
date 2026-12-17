package ultrafps.pulse.phone.clips;

import java.util.*;

/** Local video metadata only. Source/export files are resolved by the capture service
 * from canonical IDs; filenames, URIs, accounts and portable game codes are absent. */
public final class ClipsState {
    public static final int SCHEMA=1,CAP=128,MAX_WIDTH=3840,MAX_HEIGHT=2160;
    public static final long MAX_DURATION_MS=120_000,MIN_SELECTION_MS=100,MAX_BYTES=1_073_741_824L,MAX_TIME=253_402_300_799_000L;
    public int schema=SCHEMA;
    public ArrayList<Clip> clips=new ArrayList<>();
    public enum Aspect { ORIGINAL,CROP_9_16,FIT_9_16 }
    public static final class Edit {
        public long startMs,endMs;
        public Aspect aspect=Aspect.ORIGINAL;
        public Edit(){}
        public Edit(long start,long end,Aspect mode){startMs=start;endMs=end;aspect=mode;}
        public Edit copy(){return new Edit(startMs,endMs,aspect);}
        public void validate(long duration){if(duration<MIN_SELECTION_MS||duration>MAX_DURATION_MS||startMs<0||endMs>duration||endMs<startMs||endMs-startMs<MIN_SELECTION_MS||aspect==null)throw new IllegalArgumentException("Invalid clip edit");}
    }
    public static final class Clip {
        public String id="",title="",exportId="";
        public long createdAt,durationMs,sourceBytes,exportedAt;
        public int width,height,fps;
        public boolean audio;
        public Edit edit=new Edit();
        public Clip(){}
        public Clip(String id,String title,long created,long duration,int width,int height,int fps,long bytes){this.id=id;this.title=title;createdAt=created;durationMs=duration;this.width=width;this.height=height;this.fps=fps;sourceBytes=bytes;edit=new Edit(0,duration,Aspect.ORIGINAL);validate();}
        public Clip copy(){var c=new Clip();c.id=id;c.title=title;c.exportId=exportId;c.createdAt=createdAt;c.durationMs=durationMs;c.sourceBytes=sourceBytes;c.exportedAt=exportedAt;c.width=width;c.height=height;c.fps=fps;c.audio=audio;c.edit=edit==null?null:edit.copy();return c;}
        public void validate(){
            if(!uuid(id)||!label(title)||exportId==null||!exportId.isEmpty()&&!uuid(exportId)||createdAt<0||createdAt>MAX_TIME||exportedAt<0||exportedAt>MAX_TIME||width<16||width>MAX_WIDTH||height<16||height>MAX_HEIGHT||(long)width*height>8_294_400L||fps<1||fps>60||sourceBytes<1||sourceBytes>MAX_BYTES||edit==null)throw new IllegalArgumentException("Invalid local clip");
            if(exportId.isEmpty()!=(exportedAt==0)||id.equals(exportId))throw new IllegalArgumentException("Invalid exported clip metadata");edit.validate(durationMs);
        }
    }
    public static boolean uuid(String s){try{return s!=null&&UUID.fromString(s).toString().equals(s);}catch(RuntimeException invalid){return false;}}
    private static boolean label(String s){return s!=null&&!s.isBlank()&&s.length()<=64&&s.codePoints().noneMatch(cp->Character.isISOControl(cp)||cp>=0xD800&&cp<=0xDFFF);}
    public void validate(){if(schema!=SCHEMA||clips==null||clips.size()>CAP)throw new IllegalArgumentException("Unsupported clip library");var ids=new HashSet<String>();for(var c:clips){if(c==null)throw new IllegalArgumentException("Missing clip");c.validate();if(!ids.add(c.id))throw new IllegalArgumentException("Duplicate clip");}for(var c:clips)if(!c.exportId.isEmpty()&&!ids.add(c.exportId))throw new IllegalArgumentException("Duplicate exported clip");}
    public Clip find(String id){if(!uuid(id))return null;for(var c:clips)if(c.id.equals(id))return c;return null;}
    public List<Clip> snapshot(){var values=new ArrayList<Clip>();for(var c:clips)values.add(c.copy());values.sort(Comparator.comparingLong((Clip c)->c.createdAt).reversed().thenComparing(c->c.id));return List.copyOf(values);}
    public void add(Clip clip){clip.validate();if(clips.size()>=CAP||find(clip.id)!=null)throw new IllegalArgumentException("Clip library is full or duplicate");clips.add(clip.copy());}
    public boolean edit(String id,Edit edit){var c=find(id);if(c==null)return false;edit.validate(c.durationMs);c.edit=edit.copy();return true;}
    public boolean remove(String id){return uuid(id)&&clips.removeIf(c->c.id.equals(id));}
}
