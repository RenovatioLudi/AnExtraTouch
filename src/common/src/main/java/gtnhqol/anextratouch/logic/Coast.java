package gtnhqol.anextratouch.logic;

/** An Extra Touch's shore search: which water has a real coast to roll towards, and how big the wave is. */
public final class Coast {

    public static final int SMALL = 0;
    public static final int MEDIUM = 1;
    public static final int LARGE = 2;

    private static final int CENTER_BIT = 1 << 12;
    private static final int THREE_BY_THREE = 7 | (7 << 5) | (7 << 10);
    private static final int[] WINDOWS = { 0, 1, 2, 5, 6, 7, 10, 11, 12 };

    public record Shore(int x, int y, int z, double dirX, double dirZ, double distance) {
    }

    private Coast() {
    }

    /** Bits 0..24 are rows of a 5 by 5 land mask; the centre must be part of a full 3 by 3 square of land. */
    public static boolean isCoast(int landMask) {
        int mask = landMask & ((1 << 25) - 1);
        if ((mask & CENTER_BIT) == 0) return false;
        for (int shift : WINDOWS) {
            int window = THREE_BY_THREE << shift;
            if ((mask & window) == window) return true;
        }
        return false;
    }

    public static boolean landColumn(Terrain t, int x, int y, int z) {
        return t.solid(x, y, z) || t.solid(x, y + 1, z);
    }

    public static boolean coastalLand(Terrain t, int x, int y, int z) {
        int mask = 0;
        for (int dz = -2; dz <= 2; dz++) {
            for (int dx = -2; dx <= 2; dx++) {
                if (landColumn(t, x + dx, y, z + dz)) mask |= 1 << ((dz + 2) * 5 + dx + 2);
            }
        }
        return isCoast(mask);
    }

    public static boolean surfaceWater(Terrain t, int x, int y, int z) {
        return t.water(x, y, z) && !t.water(x, y + 1, z) && !t.solid(x, y + 1, z);
    }

    private static int shoreY(Terrain t, int x, int y, int z) {
        if (!t.loaded(x, y, z)) return Integer.MIN_VALUE;
        int shore = t.solid(x, y, z) ? y : t.solid(x, y + 1, z) ? y + 1 : Integer.MIN_VALUE;
        if (shore == Integer.MIN_VALUE) return shore;
        boolean beside = t.water(x - 1, y, z) || t.water(x + 1, y, z) || t.water(x, y, z - 1) || t.water(x, y, z + 1);
        return beside && coastalLand(t, x, y, z) ? shore : Integer.MIN_VALUE;
    }

    /** The closest shore in the first square ring around the water that has one, or null. */
    public static Shore nearest(Terrain t, int x, int y, int z, int search) {
        for (int radius = 1; radius <= Math.max(1, search); radius++) {
            Shore best = null;
            for (int dx = -radius; dx <= radius; dx++) {
                best = closer(t, x, y, z, x + dx, z - radius, best);
                best = closer(t, x, y, z, x + dx, z + radius, best);
            }
            for (int dz = -radius + 1; dz <= radius - 1; dz++) {
                best = closer(t, x, y, z, x - radius, z + dz, best);
                best = closer(t, x, y, z, x + radius, z + dz, best);
            }
            if (best != null) return best;
        }
        return null;
    }

    private static Shore closer(Terrain t, int x, int y, int z, int shoreX, int shoreZ, Shore best) {
        double dx = shoreX - x;
        double dz = shoreZ - z;
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (distance <= 0 || (best != null && distance >= best.distance())) return best;
        int sy = shoreY(t, shoreX, y, shoreZ);
        if (sy == Integer.MIN_VALUE) return best;
        return new Shore(shoreX, sy, shoreZ, dx / distance, dz / distance, distance);
    }

    public static int size(double distance, int surroundingWater) {
        if (distance >= 20 && surroundingWater >= 18) return LARGE;
        if (distance >= 10 && surroundingWater >= 12) return MEDIUM;
        return SMALL;
    }

    /** Water columns in the 5 by 5 around the spawn. */
    public static int surroundingWater(Terrain t, int x, int y, int z) {
        int count = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (t.water(x + dx, y, z + dz)) count++;
            }
        }
        return count;
    }
}
