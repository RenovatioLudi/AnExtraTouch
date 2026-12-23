package gtnhqol.anextratouch.logic;

/** How wet one creature is, and how often it drips. */
public final class Wetness {

    public static final int LIMIT = 400;
    private static final int INTERVAL = 10;

    public int wetness;
    private int ticks;

    public static int limit(double duration) {
        return (int) (LIMIT * duration);
    }

    public void tick(boolean inWater, boolean inRain, boolean onFire, double duration) {
        if (++ticks < INTERVAL) return;
        ticks = 0;
        int limit = limit(duration);
        if (inWater) wetness = Math.min(limit, wetness + 10);
        else if (inRain) wetness = Math.min(limit, wetness + 7);
        else if (onFire) wetness = Math.max(0, wetness - 10);
        else wetness = Math.max(0, wetness - 3);
    }

    /** Whether to drop one drip this tick (only asked out of water). */
    public boolean drips(long gameTime, double duration, double density) {
        if (wetness <= 0 || density <= 0) return false;
        float ratio = Math.min((float) wetness / limit(duration), 1f);
        int rate = Math.round((1f - ratio) * 10f / (float) density);
        return rate <= 0 || gameTime % rate == 0;
    }
}
