package gtnhqol.anextratouch.logic;

import java.util.Random;

/** One coastal wave: rolls towards its shore, breaks, slows and fades. */
public final class Wave {

    private static final float[] WIDTH = { 3.25f, 5.25f, 7.5f };
    private static final float[] DEPTH = { 2.25f, 3.25f, 4.25f };
    public static final float SURFACE_OFFSET = 0.018f;
    public static final int FRAMES = 5;

    public double x, y, z, prevX, prevY, prevZ;
    /** The last surface water under the crest: the wave is lit from there. */
    public int lightX, lightY, lightZ;
    public final double dirX, dirZ, shoreX, shoreZ;
    public double speed;
    public final float width, depth;
    public final int size;
    public int age, shoreAge, prevShoreAge;
    private int prevAge;
    public final int maxAge;
    public boolean reachedShore, playedSound, dead;

    public Wave(int waterX, int waterY, int waterZ, double surfaceY, Coast.Shore shore, int size, double scale,
            Random random) {
        this.size = size;
        x = prevX = waterX + 0.5;
        y = prevY = surfaceY + SURFACE_OFFSET;
        z = prevZ = waterZ + 0.5;
        lightX = waterX;
        lightY = waterY;
        lightZ = waterZ;
        dirX = shore.dirX();
        dirZ = shore.dirZ();
        shoreX = shore.x() + 0.5;
        shoreZ = shore.z() + 0.5;
        width = (float) (WIDTH[size] * scale);
        depth = (float) (DEPTH[size] * scale);
        speed = 0.085 + size * 0.018 + random.nextDouble() * 0.025;
        maxAge = Math.max(80, (int) (shore.distance() / speed) + 60);
    }

    public double distanceToShore() {
        return Math.hypot(shoreX - x, shoreZ - z);
    }

    /** Moves one tick. True when the crest is close enough to the shore to make its sound. */
    public boolean tick(Terrain t) {
        prevAge = age;
        prevShoreAge = shoreAge;
        prevX = x;
        prevY = y;
        prevZ = z;
        age++;
        if (reachedShore) {
            shoreAge++;
            speed *= 0.84;
            x += dirX * speed;
            z += dirZ * speed;
            y += 0.001;
            moveLight(t);
            if (shoreAge > 28) dead = true;
            return false;
        }
        x += dirX * speed;
        z += dirZ * speed;
        moveLight(t);
        int bx = (int) Math.floor(x);
        int by = (int) Math.floor(y - SURFACE_OFFSET);
        int bz = (int) Math.floor(z);
        // the surface of a source block is a little under the top of its block
        if (age >= maxAge) {
            dead = true;
            return false;
        }
        double distance = distanceToShore();
        boolean near = distance < 4;
        boolean hit = distance <= 1.2;
        if (!hit && !t.water(bx, by, bz)) {
            if (!Coast.landColumn(t, bx, by, bz)) {
                // missing water or unloaded terrain ends the wave without a false shore
                dead = true;
                return near;
            }
            // a post can hide part of a crest without being a coast
            hit = Coast.coastalLand(t, bx, by, bz);
        }
        if (hit) {
            reachedShore = true;
            shoreAge = 0;
        }
        return near;
    }

    private void moveLight(Terrain t) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        if (Coast.surfaceWater(t, bx, lightY, bz)) {
            lightX = bx;
            lightZ = bz;
        }
    }

    public int frame(float partial) {
        if (reachedShore) {
            float a = prevShoreAge + (shoreAge - prevShoreAge) * partial;
            return Math.max(0, Math.min(FRAMES - 1, (int) (a / 5f)));
        }
        float a = prevAge + (age - prevAge) * partial;
        return Math.max(0, (int) (a / 7f) % FRAMES);
    }

    public float alpha(float partial) {
        if (reachedShore) {
            float a = prevShoreAge + (shoreAge - prevShoreAge) * partial;
            return a <= 10f ? 1f : Math.max(0f, 1f - (a - 10f) / 18f);
        }
        float a = prevAge + (age - prevAge) * partial;
        return Math.min(1f, a / 10f);
    }

    /** The breaking sound's volume before the listener's distance; {@code roll} is 0..1. */
    public float soundVolume(double configured, float rain, float thunder, float roll) {
        float overcast = Math.min(1f, Math.max(0f, (rain + thunder) / 3f));
        return (float) configured * (1f + overcast * 0.5f) * (2.5f + size * 0.5f) * (0.75f + roll * 0.5f);
    }
}
