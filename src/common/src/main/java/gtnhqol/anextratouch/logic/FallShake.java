package gtnhqol.anextratouch.logic;

/** How hard the camera shakes while falling and on landing. */
public final class FallShake {

    private FallShake() {
    }

    /** 0..1: how far {@code fall} is from {@code min} to {@code max}. */
    public static double share(double fall, double min, double max) {
        double t = (fall - min) / Math.max(0.0001, max - min);
        return t < 0 ? 0 : Math.min(1, t);
    }

    public static double falling(double fall, double min, double max, double intensity) {
        if (fall < min) return 0;
        double t = share(fall, min, max);
        return intensity * t * t;
    }

    public static double landing(double fall, double min, double max, double maxTrauma) {
        if (fall < min) return 0;
        double t = share(fall, min, max);
        return maxTrauma * t * t;
    }
}
