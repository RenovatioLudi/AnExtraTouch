package gtnhqol.anextratouch.logic;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/** Counts passes through each plant of one dimension until it breaks. */
public final class Trampling {

    private static final class Data {
        int count;
        int threshold;
        long last;
    }

    private final Map<Long, Data> blocks = new HashMap<>();
    private final Random random = new Random();

    /** Records a pass through {@code pos}; true when the plant should break now. */
    public boolean pass(long pos, long time, int minPasses, int maxPasses, int forgetMinutes) {
        Data d = blocks.get(pos);
        if (d != null && time - d.last > forgetMinutes * 1200L) d = null;
        if (d == null) {
            d = new Data();
            d.threshold = minPasses + random.nextInt(Math.max(1, maxPasses - minPasses + 1));
            blocks.put(pos, d);
        }
        d.count++;
        d.last = time;
        if (d.count < d.threshold) return false;
        blocks.remove(pos);
        return true;
    }

    public void sweep(long time, int forgetMinutes) {
        blocks.values().removeIf(d -> time - d.last > forgetMinutes * 1200L);
    }

    public int size() {
        return blocks.size();
    }
}
