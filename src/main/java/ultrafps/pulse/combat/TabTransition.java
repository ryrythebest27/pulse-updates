package ultrafps.pulse.combat;

/** Short, time-based menu transitions that can be redirected during a fast second click. */
public final class TabTransition {
    private static final long DURATION = 180_000_000L;
    private int selected = -1;
    private float from;
    private long started;

    public void select(int index, long now) {
        if (selected == index) return;
        from = selected < 0 ? index : position(now);
        started = selected < 0 ? now - DURATION : now;
        selected = index;
    }

    public float position(long now) {
        return from + (selected - from) * (1 - remaining(now));
    }

    public float remaining(long now) {
        float remaining = 1 - Math.clamp((float) (now - started) / DURATION, 0, 1);
        return remaining * remaining * remaining;
    }
}
