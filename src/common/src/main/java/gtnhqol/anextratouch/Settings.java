package gtnhqol.anextratouch;

import java.io.IOException;
import java.io.StringReader;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.function.Consumer;

/**
 * The settings in config/anextratouch.properties. Names and defaults are An Extra Touch's. A value that can't be
 * read keeps its default; a number outside its range is moved to the nearest end.
 */
public final class Settings {

    /** The allowed range of a number. */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    public @interface Range {
        double min();

        double max();
    }

    /** Starts a group: the comment above it in the file and the page name on the settings screen. */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    public @interface Group {
        String value();
    }

    @Group("general")
    /** Stay quiet where an installed mod already plays the same effect. */
    public boolean yieldToOtherMods = true;

    @Group("wetness")
    public boolean wetParticlesEnabled = true;
    public boolean wetnessRainEnabled = true;
    @Range(min = 0.1, max = 100) public double wetnessDuration = 1.0;
    @Range(min = 0.1, max = 100) public double wetnessParticleDensity = 1.0;
    public String[] wetnessEntityBlacklist = { "minecraft:silverfish", "minecraft:endermite", "minecraft:bee" };
    /** false turns the list above into the only creatures that drip. */
    public boolean wetnessEntityListIsBlacklist = true;

    @Group("steam_and_lava")
    public boolean steamEnabled = true;
    public boolean lavaJetsEnabled = true;
    @Range(min = 4, max = 32) public int thermalEffectRange = 16;
    @Range(min = 16, max = 512) public int thermalEffectMaxSources = 128;
    @Range(min = 0, max = 4) public double steamParticleDensity = 1.0;
    @Range(min = 0, max = 0.05) public double lavaJetChance = 0.0005;
    @Range(min = 0, max = 1) public double lavaJetSoundVolume = 0.5;
    public String[] steamSourceBlocks = { "minecraft:water", "minecraft:water_cauldron" };
    public String[] steamHeatBlocks = { "minecraft:lava", "minecraft:furnace[lit]" };
    public String[] lavaJetSourceBlocks = { "minecraft:lava" };

    @Group("waterfall")
    public boolean waterfallSoundEnabled = true;
    @Range(min = 0, max = 2) public double waterfallSoundVolume = 1.0;
    @Range(min = 0, max = 256) public double waterfallSoundRange = 64;
    @Range(min = 0, max = 3) public double waterfallSoundCutoff = 0.0;

    @Group("waves")
    public boolean wavesEnabled = true;
    @Range(min = 1, max = 64) public int waveSearchDistance = 14;
    @Range(min = 8, max = 256) public int waveSpawnDistance = 64;
    @Range(min = 0, max = 16) public double waveSpawnAmount = 0.7;
    @Range(min = 0, max = Integer.MAX_VALUE) public int waveSpawnFrequency = 20;
    @Range(min = 0, max = 256) public int waveSpawnDistanceFromShoreMin = 4;
    @Range(min = 0, max = 512) public int waveSpawnDistanceFromShoreMax = 48;
    @Range(min = 0, max = 360) public int waveSpawningFOVLimit = 140;
    @Range(min = 0, max = 10) public double waveVolume = 1.0;
    @Range(min = 0, max = 512) public double waveSoundRange = 128;
    @Range(min = 0, max = Integer.MAX_VALUE) public int waveBreakingSoundChance = 40;
    @Range(min = 0.1, max = 8) public double waveScale = 1.0;
    /** Not in the original: its code asks for this glow, but it didn't show in a 1.7.10 test. */
    public boolean waveFullMoonGlow = true;
    public String[] waveBiomes = { "#minecraft:is_ocean", "#minecraft:is_beach", "minecraft:stony_shore" };
    /** No waves in these, even where the list above allows them. */
    public String[] waveBiomeBlacklist = {};

    @Group("thunder")
    public boolean thunderSoundsEnabled = true;
    @Range(min = 0, max = 1) public double thunderSoundVolume = 1.0;

    @Group("camera")
    public boolean cameraOverhaulEnabled = true;
    public boolean cameraOverhaulThirdPerson = true;
    public boolean cameraDisableWhilePaused = true;
    @Range(min = 0, max = 100) public double cameraShakeMaxIntensity = 2.5;
    @Range(min = 0.1, max = 100) public double cameraShakeMaxFrequency = 6.0;
    public boolean cameraFallingShakeEnabled = true;
    @Range(min = 0, max = 1000) public double cameraFallingShakeMinDistance = 3;
    @Range(min = 0.1, max = 1000) public double cameraFallingShakeMaxDistance = 16;
    @Range(min = 0, max = 100) public double cameraFallingShakeIntensity = 1.2;
    @Range(min = 0.1, max = 100) public double cameraFallingShakeFrequency = 1.4;
    public boolean cameraFallShakeEnabled = true;
    @Range(min = 0, max = 1000) public double cameraFallShakeMinDistance = 4;
    @Range(min = 0.1, max = 1000) public double cameraFallShakeMaxDistance = 20;
    @Range(min = 0, max = 1) public double cameraFallShakeMaxTrauma = 0.45;
    @Range(min = 0.1, max = 100) public double cameraFallShakeFrequency = 0.8;
    @Range(min = 0.05, max = 100) public double cameraFallShakeLength = 0.55;
    public boolean cameraSoundShakesEnabled = true;
    /** One rule per entry: sound=..;trauma=..;radius=..;frequency=..;duration=.. (entries split by |). */
    public String[] cameraSoundShakes = {
        "sound=entity.ender_dragon.growl;trauma=0.7;radius=80;frequency=2.0;duration=2.5",
        "sound=entity.ender_dragon.death;trauma=1.0;radius=120;frequency=0.3;duration=11.0",
        "sound=entity.wither.spawn;trauma=0.5;radius=60;frequency=0.3;duration=2.0",
        "sound=entity.wither.ambient;trauma=0.15;radius=40;frequency=0.5;duration=0.8",
        "sound=entity.wither.death;trauma=0.7;radius=80;frequency=0.3;duration=2.5",
        "sound=entity.wither.shoot;trauma=0.1;radius=30;frequency=1.0;duration=0.3" };

    @Group("trampling")
    public boolean tramplingEnabled = false;
    @Range(min = 1, max = 100) public int tramplingMinPasses = 3;
    @Range(min = 1, max = 100) public int tramplingMaxPasses = 8;
    @Range(min = 1, max = 60) public int tramplingForgetTime = 5;
    /** Block ids. 1.7.10's tallgrass, double_plant and deadbush are these today. */
    public String[] tramplingBlocks = { "minecraft:short_grass", "minecraft:grass", "minecraft:tall_grass",
        "minecraft:fern", "minecraft:large_fern", "minecraft:dead_bush", "minecraft:sunflower", "minecraft:lilac",
        "minecraft:rose_bush", "minecraft:peony" };
    public String[] tramplingEntityList = { "minecraft:player" };
    public boolean tramplingEntityListIsBlacklist = false;

    @Group("sounds")
    public boolean itemThrowSoundsEnabled = true;
    public boolean extraScreenshots = true;
    public boolean extraEntityPoof = false;
    // these three need NEI Rewrite; extraCreativeActions covers giving, copying and deleting
    public boolean extraBookmarks = true;
    public boolean extraScreenScroll = true;
    public boolean extraCreativeActions = true;
    @Range(min = 0, max = 2) public double extraSoundsVolume = 1.0;

    /** The settings, in file order. */
    public static List<Field> fields() {
        List<Field> out = new ArrayList<>();
        for (Field f : Settings.class.getDeclaredFields()) {
            if (!Modifier.isStatic(f.getModifiers()) && Modifier.isPublic(f.getModifiers())) out.add(f);
        }
        return out;
    }

    public String text(Field f) {
        try {
            Object v = f.get(this);
            return v instanceof String[] list ? String.join(list.length > 0 && list[0].contains(";") ? " | " : ", ", list)
                    : String.valueOf(v);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Sets one setting from text; false (and no change) if the text can't be read. */
    public boolean set(Field f, String value) {
        String v = value.trim();
        Range r = f.getAnnotation(Range.class);
        try {
            if (f.getType() == boolean.class) {
                String b = v.toLowerCase(Locale.ROOT);
                if (!b.equals("true") && !b.equals("false")) return false;
                f.setBoolean(this, b.equals("true"));
            } else if (f.getType() == int.class) {
                long n = Long.parseLong(v);
                if (r != null) n = (long) Math.max(r.min(), Math.min(r.max(), n));
                f.setInt(this, (int) n);
            } else if (f.getType() == double.class) {
                double n = Double.parseDouble(v);
                if (!Double.isFinite(n)) return false;
                if (r != null) n = Math.max(r.min(), Math.min(r.max(), n));
                f.setDouble(this, n);
            } else {
                List<String> parts = new ArrayList<>();
                String split = f.getName().equals("cameraSoundShakes") ? "\\|" : ",";
                for (String part : v.split(split)) {
                    if (!part.trim().isEmpty()) parts.add(part.trim());
                }
                f.set(this, parts.toArray(new String[0]));
            }
            return true;
        } catch (NumberFormatException e) {
            return false;
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /** False for a file that exists but can't be read at all, which load would answer with the defaults. */
    public static boolean readable(Path file) {
        if (!Files.exists(file)) return true;
        try {
            new Properties().load(new StringReader(new String(Files.readAllBytes(file), StandardCharsets.UTF_8)));
            return true;
        } catch (IOException | IllegalArgumentException e) {
            return false;
        }
    }

    /** Reads {@code file}; writes it with the defaults when it doesn't exist. */
    public static Settings load(Path file, Consumer<String> warn) {
        Settings s = new Settings();
        try {
            if (Files.exists(file)) {
                Properties p = new Properties();
                // decoded leniently: one bad byte should not throw away every setting
                p.load(new StringReader(new String(Files.readAllBytes(file), StandardCharsets.UTF_8)));
                for (Field f : fields()) {
                    String v = p.getProperty(f.getName());
                    if (v != null && !s.set(f, v)) warn.accept("Ignoring " + f.getName() + "=" + v + " in " + file);
                }
            } else {
                s.save(file, warn);
            }
        } catch (IOException | IllegalArgumentException e) {
            warn.accept("Could not read " + file + ", using the defaults: " + e);
        }
        return s;
    }

    public String describe() {
        StringBuilder out = new StringBuilder("# An Extra Touch. Lists are separated by commas (camera sound rules by |).\n");
        for (Field f : fields()) {
            Group g = f.getAnnotation(Group.class);
            if (g != null) out.append("\n# ").append(g.value().replace('_', ' ')).append('\n');
            Range r = f.getAnnotation(Range.class);
            if (r != null) out.append("# ").append(number(r.min())).append(" to ").append(number(r.max())).append('\n');
            out.append(f.getName()).append('=').append(text(f).replace("\\", "\\\\")).append('\n');
        }
        return out.toString();
    }

    private static String number(double d) {
        return d == Math.rint(d) ? String.valueOf((long) d) : String.valueOf(d);
    }

    public void save(Path file, Consumer<String> warn) {
        try {
            if (file.getParent() != null) Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.write(tmp, describe().getBytes(StandardCharsets.UTF_8));
            try {
                Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            warn.accept("Could not save " + file + ": " + e);
        }
    }
}
