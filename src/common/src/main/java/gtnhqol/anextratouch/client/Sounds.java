package gtnhqol.anextratouch.client;

import gtnhqol.anextratouch.AnExtraTouch;
import gtnhqol.anextratouch.Settings;
import gtnhqol.anextratouch.logic.SoundShakeRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
//#if <=1.21.1
import net.minecraft.resources.ResourceLocation;
//#else
import net.minecraft.resources.Identifier;
//#endif
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/** The mod's own sounds, and the changes to the game's: thunder, throws and sounds that shake the camera. */
public final class Sounds {

    private static final RandomSource RANDOM = RandomSource.create();
    private static SoundShakeRules rules;
    private static int rulesFor = -1;

    private Sounds() {
    }

    static SoundEvent event(String path) {
        return SoundEvent.createVariableRangeEvent(Ids.mod(path));
    }

    /** A flat sound, the same wherever the listener is. */
    static SimpleSoundInstance flat(SoundEvent event, SoundSource source, float volume, float pitch) {
        //#if <=1.21.1
        return new SimpleSoundInstance(event.getLocation(), source, volume, pitch, RANDOM, false, 0,
                SoundInstance.Attenuation.NONE, 0, 0, 0, true);
        //#else
        return new SimpleSoundInstance(event.location(), source, volume, pitch, RANDOM, false, 0,
                SoundInstance.Attenuation.NONE, 0, 0, 0, true);
        //#endif
    }

    static SimpleSoundInstance at(SoundEvent event, SoundSource source, float volume, float pitch, double x,
            double y, double z) {
        //#if <=1.21.1
        return new SimpleSoundInstance(event.getLocation(), source, volume, pitch, RANDOM, false, 0,
                SoundInstance.Attenuation.LINEAR, x, y, z, false);
        //#else
        return new SimpleSoundInstance(event.location(), source, volume, pitch, RANDOM, false, 0,
                SoundInstance.Attenuation.LINEAR, x, y, z, false);
        //#endif
    }

    static void play(SoundInstance sound) {
        Minecraft.getInstance().getSoundManager().play(sound);
    }

    /** Sees every sound before the game plays it; returns the sound to play instead. */
    public static SoundInstance replace(SoundInstance sound) {
        if (sound == null || sound instanceof FadingSound) return sound;
        //#if <=1.21.1
        ResourceLocation id = sound.getLocation();
        //#else
        Identifier id = sound.getIdentifier();
        //#endif
        Settings s = AnExtraTouch.settings();
        String namespace = id.getNamespace();
        String path = id.getPath();
        if (namespace.equals("minecraft")) {
            if (path.equals("entity.lightning_bolt.thunder") && AnExtraTouch.thunderOn()) {
                return thunder(sound, s);
            }
            if (s.itemThrowSoundsEnabled && isThrow(path)) return thrown(sound);
        }
        if (s.cameraOverhaulEnabled && s.cameraSoundShakesEnabled) shake(sound, namespace, path);
        return sound;
    }

    static boolean isThrow(String path) {
        return switch (path) {
            case "entity.splash_potion.throw", "entity.lingering_potion.throw", "entity.snowball.throw",
                    "entity.egg.throw", "entity.ender_pearl.throw", "entity.experience_bottle.throw" -> true;
            default -> false;
        };
    }

    /** The volume the game would use; a sound only has one after it has picked its file. */
    private static float volumeOf(SoundInstance sound) {
        SoundManager manager = Minecraft.getInstance().getSoundManager();
        //#if <=26.2
        if (sound.resolve(manager) == null) return 0;
        //#elif <=26.3
        if (sound.getOrResolve(manager) == null) return 0;
        //#else
        if (!sound.resolveAndSelectSound(manager)) return 0;
        //#endif
        return sound.getVolume();
    }

    private static SoundInstance thunder(SoundInstance vanilla, Settings s) {
        float volume = Math.max(0, Math.min(1, volumeOf(vanilla)));
        return flat(event("weather.thunder"), SoundSource.WEATHER,
                (float) (volume * s.thunderSoundVolume), vanilla.getPitch());
    }

    private static SoundInstance thrown(SoundInstance vanilla) {
        float volume = volumeOf(vanilla);
        SoundEvent witch = SoundEvent.createVariableRangeEvent(Ids.vanilla("entity.witch.throw"));
        return at(witch, SoundSource.PLAYERS, volume, 0.9f + RANDOM.nextFloat() * 0.2f, vanilla.getX(),
                vanilla.getY(), vanilla.getZ());
    }

    private static void shake(SoundInstance sound, String namespace, String path) {
        if (rulesFor != AnExtraTouch.revision()) {
            rulesFor = AnExtraTouch.revision();
            rules = new SoundShakeRules(AnExtraTouch.settings().cameraSoundShakes, AnExtraTouch.LOGGER::warn);
        }
        SoundShakeRules.Rule rule = rules.isEmpty() ? null : rules.find(namespace, path);
        if (rule == null) return;
        float volume = volumeOf(sound);
        if (volume <= 0) return;
        CameraShake.soundShake(rule, volume, sound.isRelative(), sound.getX(), sound.getY(), sound.getZ());
    }
}
