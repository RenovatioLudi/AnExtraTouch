/*
 * Screen shakes from Camera Overhaul by Mirsario (GPL-3.0), as An Extra Touch carries them.
 */
package gtnhqol.anextratouch.logic;

import java.util.Random;
import org.joml.SimplexNoise;

/** Up to 64 decaying shakes, summed into pitch, yaw and roll offsets in degrees. */
public final class ScreenShakes {

    public static final class Shake {
        public float trauma = 0.5f;
        public float radius = 10f;
        public float frequency = 1f;
        public float lengthInSeconds = 2f;
        private boolean positioned;
        private double x, y, z;
        private double startTime;
        private float noiseX, noiseY, noiseZ;
        private boolean active;

        public void at(double px, double py, double pz) {
            positioned = true;
            x = px;
            y = py;
            z = pz;
        }
    }

    private final Shake[] slots = new Shake[64];
    private final Random random = new Random();
    private double lastTime;
    public double pitch;
    public double yaw;
    public double roll;

    /** A free slot reset to the defaults, or a throwaway one when all are busy. */
    public Shake create() {
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == null) slots[i] = new Shake();
            if (!slots[i].active) return reset(slots[i]);
        }
        return new Shake();
    }

    /** Restarts {@code old} if it is still running, else takes a new slot. */
    public Shake recreate(Shake old) {
        return old != null && old.active ? reset(old) : create();
    }

    private Shake reset(Shake s) {
        s.trauma = 0.5f;
        s.radius = 10f;
        s.frequency = 1f;
        s.lengthInSeconds = 2f;
        s.positioned = false;
        s.startTime = lastTime;
        s.noiseX = random.nextFloat() * 256f;
        s.noiseY = random.nextFloat() * 256f;
        s.noiseZ = random.nextFloat() * 256f;
        s.active = true;
        return s;
    }

    public void update(double time, double camX, double camY, double camZ, float maxIntensity, float maxFrequency) {
        lastTime = time;
        float total = 0f;
        double nx = 0, ny = 0, nz = 0;
        for (Shake s : slots) {
            if (s == null || !s.active) continue;
            float progress = s.lengthInSeconds > 0f
                    ? (float) Math.min(Math.max((time - s.startTime) / s.lengthInSeconds, 0.0), 1.0)
                    : 1f;
            if (progress >= 1f) {
                s.active = false;
                continue;
            }
            float decay = 1f - progress;
            float intensity = Math.min(Math.max(s.trauma, 0f), 1f) * (decay * decay);
            if (s.positioned) {
                double dx = camX - s.x, dy = camY - s.y, dz = camZ - s.z;
                float distance = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                float factor = 1f - Math.min(1f, distance / s.radius);
                intensity *= factor * factor;
            }
            if (intensity <= 0f || !Float.isFinite(intensity)) continue;
            float step = (float) ((time - s.startTime) * maxFrequency * s.frequency);
            nx += SimplexNoise.noise(step, s.noiseX) * intensity;
            ny += SimplexNoise.noise(step, s.noiseY) * intensity;
            nz += SimplexNoise.noise(step, s.noiseZ) * intensity;
            total += intensity;
        }
        if (total > 1f) {
            nx /= total;
            ny /= total;
            nz /= total;
        }
        pitch = nx * maxIntensity;
        yaw = ny * maxIntensity;
        roll = nz * maxIntensity;
    }

    public void clear() {
        for (Shake s : slots) {
            if (s != null) s.active = false;
        }
        pitch = yaw = roll = 0;
    }
}
