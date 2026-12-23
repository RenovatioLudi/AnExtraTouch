package gtnhqol.anextratouch.logic;

/** The scroll sound's limiter: one tick per 20 ms at most, a little higher the faster the wheel turns. */
public final class ScrollPitch {

    private long last = Long.MIN_VALUE;

    /** The pitch for a scroll at {@code now} milliseconds, or 0 to stay silent. */
    public float at(long now) {
        long elapsed = last == Long.MIN_VALUE ? Long.MAX_VALUE : now - last;
        if (elapsed <= 20) return 0;
        last = now;
        return 0.9F + 0.1F * Math.min(1, 50.0F / elapsed);
    }
}
