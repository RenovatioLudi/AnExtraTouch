package gtnhqol.anextratouch.client;

//#if <=1.21.1
import net.minecraft.client.Minecraft;
//#endif
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * A positioned sound with a straight-line falloff to {@code range}, worked out here: the game's own falloff stops
 * at the range in sounds.json, and OpenAL doesn't fade stereo files at all.
 */
final class FadingSound extends AbstractTickableSoundInstance {

    /** Sounds that are heard spread around the listener when closer than this (0 = a point). */
    private final float sourceRadius;
    private float base;
    private double range;

    FadingSound(SoundEvent event, SoundSource category, float base, float pitch, double x, double y, double z,
            double range, boolean loop, float sourceRadius) {
        super(event, category, RandomSource.create());
        this.sourceRadius = sourceRadius;
        this.base = base;
        this.pitch = pitch;
        this.x = x;
        this.y = y;
        this.z = z;
        this.range = range;
        this.looping = loop;
        this.delay = 0;
        this.attenuation = SoundInstance.Attenuation.NONE;
        fade();
    }

    float sourceRadius() {
        return sourceRadius;
    }

    void update(float newBase, double newRange) {
        base = newBase;
        range = newRange;
    }

    void end() {
        stop();
    }

    private void fade() {
        Vec3 ear = ClientHooks.cameraPosition();
        double distance = ear.distanceTo(new Vec3(x, y, z));
        double gain = range <= 0 ? 0 : Math.max(0, 1 - distance / range);
        //#if <=1.21.1
        // the game clamps after the slider here, as 1.7.10 did, so a loud sound stays loud with the slider down
        float loudest = 1 / Math.max(0.001f, slider());
        //#else
        float loudest = 1;
        //#endif
        volume = (float) (Math.max(0, Math.min(loudest, base)) * gain);
    }

    @Override
    public void tick() {
        fade();
    }

    //#if <=1.21.1
    private float slider() {
        return Minecraft.getInstance().options.getSoundSourceVolume(getSource());
    }
    //#endif

    @Override
    public boolean canStartSilent() {
        //#if <=1.21.1
        // with its slider at 0 the game drops the sound but keeps ticking it for ever, so don't let it start
        return slider() > 0;
        //#else
        return true;
        //#endif
    }
}
