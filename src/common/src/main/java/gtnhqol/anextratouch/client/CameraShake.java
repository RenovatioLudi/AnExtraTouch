package gtnhqol.anextratouch.client;

import gtnhqol.anextratouch.AnExtraTouch;
import gtnhqol.anextratouch.Settings;
import gtnhqol.anextratouch.logic.FallShake;
import gtnhqol.anextratouch.logic.ScreenShakes;
import gtnhqol.anextratouch.logic.SoundShakeRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.SimplexNoise;

/** The falling, landing and sound shakes, as view offsets in degrees. */
public final class CameraShake {

    private static final ScreenShakes SHAKES = new ScreenShakes();
    private static ScreenShakes.Shake landing;
    private static long lastNanos;
    private static double time;
    private static double lastFall;
    private static float pitch, yaw, roll;

    private CameraShake() {
    }

    public static float pitch() {
        return pitch;
    }

    public static float yaw() {
        return yaw;
    }

    public static float roll() {
        return roll;
    }

    static void reset() {
        SHAKES.clear();
        lastNanos = 0;
        lastFall = 0;
        pitch = yaw = roll = 0;
    }

    static void soundShake(SoundShakeRules.Rule rule, float volume, boolean relative, double x, double y, double z) {
        ScreenShakes.Shake shake = SHAKES.create();
        shake.trauma = rule.trauma() * volume;
        shake.radius = rule.radius();
        shake.frequency = rule.frequency();
        shake.lengthInSeconds = rule.duration();
        if (!relative) shake.at(x, y, z);
    }

    /** Once a client tick: the landing shake. */
    static void tick(LocalPlayer player) {
        Settings s = AnExtraTouch.settings();
        if (player.onGround()) {
            if (s.cameraOverhaulEnabled && s.cameraFallShakeEnabled) {
                double trauma = FallShake.landing(lastFall, s.cameraFallShakeMinDistance,
                        s.cameraFallShakeMaxDistance, s.cameraFallShakeMaxTrauma);
                if (trauma > 0) {
                    landing = SHAKES.recreate(landing);
                    landing.trauma = (float) trauma;
                    landing.frequency = (float) s.cameraFallShakeFrequency;
                    landing.lengthInSeconds = (float) s.cameraFallShakeLength;
                }
            }
            lastFall = 0;
        } else {
            // water, ladders and flying all reset the game's own fall distance, so follow it down as well as up
            lastFall = player.fallDistance;
        }
    }

    /** Once a frame, when the camera is placed. */
    public static void frame(Entity entity) {
        Settings s = AnExtraTouch.settings();
        Minecraft mc = Minecraft.getInstance();
        if (!s.cameraOverhaulEnabled || (entity instanceof LivingEntity living && living.isSleeping())) {
            SHAKES.clear();
            pitch = yaw = roll = 0;
            lastNanos = 0;
            return;
        }
        // keep the last offsets while paused, so the view doesn't jump
        if (s.cameraDisableWhilePaused && mc.isPaused()) {
            lastNanos = 0;
            return;
        }
        long now = System.nanoTime();
        if (lastNanos != 0) time += (now - lastNanos) / 1.0e9;
        lastNanos = now;

        Vec3 eye = entity.getEyePosition();
        SHAKES.update(time, eye.x, eye.y, eye.z, (float) s.cameraShakeMaxIntensity, (float) s.cameraShakeMaxFrequency);
        double p = SHAKES.pitch;
        double y = SHAKES.yaw;

        boolean flying = entity instanceof Player player && player.getAbilities().flying;
        if (s.cameraFallingShakeEnabled && !flying && !entity.onGround() && entity.getDeltaMovement().y < -0.02) {
            double intensity = FallShake.falling(entity.fallDistance, s.cameraFallingShakeMinDistance,
                    s.cameraFallingShakeMaxDistance, s.cameraFallingShakeIntensity);
            if (intensity > 0) {
                float step = (float) (time * s.cameraFallingShakeFrequency);
                p += SimplexNoise.noise(step, 9001) * intensity;
                y += SimplexNoise.noise(step, 13337) * intensity;
            }
        }
        pitch = (float) p;
        yaw = (float) y;
        roll = (float) SHAKES.roll;
        // the shakes keep running out of sight, so one isn't waiting when the view comes back
        if (!s.cameraOverhaulThirdPerson && !mc.options.getCameraType().isFirstPerson()) pitch = yaw = roll = 0;
    }
}
