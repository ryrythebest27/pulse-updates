package ultrafps.pulse.phone.clips;

/** Pure bounded editor transport. Playback time is real source time; actual decoded
 * frames come from the coordinator. No generated animation substitutes for video. */
public final class ClipsTimeline {
    private final long duration;
    private final ClipsState.Edit edit;
    private long position,anchorNanos,anchorPosition;
    private boolean playing;
    public ClipsTimeline(long duration,ClipsState.Edit edit){edit.validate(duration);this.duration=duration;this.edit=edit.copy();position=edit.startMs;}
    public ClipsState.Edit edit(){return edit.copy();}
    public long duration(){return duration;}
    public long position(){return position;}
    public boolean playing(){return playing;}
    public void aspect(ClipsState.Aspect mode){if(mode==null)throw new IllegalArgumentException("Clip aspect");edit.aspect=mode;}
    public long at(double fraction){if(!Double.isFinite(fraction))throw new IllegalArgumentException("Timeline coordinate");return Math.round(Math.clamp(fraction,0,1)*duration);}
    public void seek(long value){playing=false;position=Math.clamp(value,edit.startMs,edit.endMs);}
    public void start(long value){playing=false;edit.startMs=Math.clamp(value,0,edit.endMs-ClipsState.MIN_SELECTION_MS);position=Math.clamp(position,edit.startMs,edit.endMs);}
    public void end(long value){playing=false;edit.endMs=Math.clamp(value,edit.startMs+ClipsState.MIN_SELECTION_MS,duration);position=Math.clamp(position,edit.startMs,edit.endMs);}
    public void toggle(long nowNanos){if(playing){update(nowNanos);playing=false;return;}if(position>=edit.endMs)position=edit.startMs;playing=true;anchorNanos=nowNanos;anchorPosition=position;}
    public void pause(){playing=false;}
    public void update(long nowNanos){if(!playing)return;long elapsed=nowNanos-anchorNanos;if(elapsed<0){playing=false;return;}long ms=elapsed/1_000_000;long remain=edit.endMs-anchorPosition;if(ms>=remain){position=edit.endMs;playing=false;}else position=anchorPosition+ms;}
}
