package ultrafps.pulse.phone.call;

/** One GPU copy ticket. A canceled completion can never clear or map a newer copy. */
public final class CameraReadbackState {
    private long sequence,active;
    public boolean pending(){return active!=0;}
    public long begin(){if(pending())throw new IllegalStateException("A phone copy is already pending");active=++sequence;return active;}
    public boolean current(long ticket){return ticket!=0&&ticket==active;}
    public boolean finish(long ticket){if(!current(ticket))return false;active=0;return true;}
    /** Only after a GPU fence proves the copy no longer uses its target/buffer. */
    public void cancelAfterFence(){active=0;}
}
