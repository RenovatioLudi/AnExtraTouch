package gtnhqol.anextratouch.logic;

/** Where water falls into water, and how that sounds. */
public final class Cascade {

    public static final int MAX_SOUNDS = 6;
    private static final int[] VARIANT = { 0, 0, 1, 1, 2, 3, 3, 4, 4, 5, 5 };

    private Cascade() {
    }

    /** 0 where there is no waterfall, else 1 to 4. */
    public static int strength(Terrain t, int x, int y, int z) {
        if (!t.fallingWater(x, y, z) || !t.water(x, y - 1, z) || !t.water(x, y - 2, z)) return 0;
        int strength = 0;
        boolean open = t.air(x, y, z - 1) || t.air(x + 1, y, z) || t.air(x, y, z + 1) || t.air(x - 1, y, z);
        if (t.stillWater(x, y - 1, z) && open) {
            if (t.water(x, y - 1, z - 1)) strength++;
            if (t.water(x + 1, y - 1, z)) strength++;
            if (t.water(x, y - 1, z + 1)) strength++;
            if (t.water(x - 1, y - 1, z)) strength++;
        }
        if (strength > 0) return strength;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((dx == 0 && dz == 0) || !t.air(x + dx, y, z + dz) || !t.waterSource(x + dx, y - 1, z + dz)) continue;
                if (++strength >= 4) return strength;
            }
        }
        return strength;
    }

    /** Which of waterfall0 to waterfall5 to play. */
    public static int variant(float strength) {
        return VARIANT[Math.max(0, Math.min(VARIANT.length - 1, Math.round(strength * 4f)))];
    }

    public static float volume(float strength, double configured) {
        float s = Math.max(0f, Math.min(2f, strength));
        return (float) configured * (0.45f + s * 0.45f);
    }
}
