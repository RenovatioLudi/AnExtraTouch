package gtnhqol.anextratouch.logic;

import java.util.LinkedHashMap;
import java.util.Map;

/** The bounded set of steam and lava-jet sources near the camera. */
public final class Thermal {

    public static final int SCAN_BUDGET = 384;
    public static final int MAX_JETS = 8;
    public static final int MAX_PARTICLES = 24;
    public static final int JET_INTERVAL = 3;

    public static final class Source {
        public final boolean steam;
        public final boolean solid;
        public int strength;
        public double height;
        public final int x, y, z;

        public Source(boolean steam, boolean solid, int strength, double height, int x, int y, int z) {
            this.steam = steam;
            this.solid = solid;
            this.strength = strength;
            this.height = height;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public double distanceSq(double px, double py, double pz) {
            double dx = px - (x + 0.5), dy = py - (y + 0.5), dz = pz - (z + 0.5);
            return dx * dx + dy * dy + dz * dz;
        }
    }

    public final LinkedHashMap<Long, Source> sources = new LinkedHashMap<>();

    /**
     * Adds or refreshes a source. When full, steam first takes the place of a lava source (so a lava lake can't
     * fill the whole set), else the farthest source goes if the new one is nearer. Returns the key removed, or
     * null.
     */
    public Long offer(long key, Source s, int cap, double px, double py, double pz) {
        if (sources.containsKey(key)) {
            sources.put(key, s);
            return null;
        }
        if (cap <= 0) return null;
        if (sources.size() < cap) {
            sources.put(key, s);
            return null;
        }
        if (s.steam) {
            for (Map.Entry<Long, Source> e : sources.entrySet()) {
                if (!e.getValue().steam) {
                    Long gone = e.getKey();
                    sources.remove(gone);
                    sources.put(key, s);
                    return gone;
                }
            }
        }
        Long farthest = null;
        double distance = -1;
        for (Map.Entry<Long, Source> e : sources.entrySet()) {
            double d = e.getValue().distanceSq(px, py, pz);
            if (d > distance) {
                distance = d;
                farthest = e.getKey();
            }
        }
        if (farthest != null && s.distanceSq(px, py, pz) < distance) {
            sources.remove(farthest);
            sources.put(key, s);
            return farthest;
        }
        return null;
    }
}
