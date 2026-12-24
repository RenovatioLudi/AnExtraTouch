package gtnhqol.anextratouch;

import com.mojang.logging.LogUtils;
import java.nio.file.Path;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import org.slf4j.Logger;

/** What both sides share: the settings and which other mods are installed. Server code must not load client/. */
public final class AnExtraTouch {

    public static final String MODID = "anextratouch";
    public static final Logger LOGGER = LogUtils.getLogger();

    /** Set by the loader module before anything reads the settings. */
    private static Predicate<String> modLoaded = id -> false;
    private static Path configFile;
    private static Settings settings = new Settings();
    private static int revision;

    /** The client's death poof; stays empty on a dedicated server. */
    public static Consumer<LivingEntity> deathPoof = entity -> { };

    private AnExtraTouch() {
    }

    public static void init(Path configDir, Predicate<String> isModLoaded) {
        modLoaded = isModLoaded;
        configFile = configDir.resolve(MODID + ".properties");
        settings = Settings.load(configFile, LOGGER::warn);
        revision++;
    }

    public static Settings settings() {
        return settings;
    }

    /** Grows whenever a setting changes, so caches built from settings can be rebuilt. */
    public static int revision() {
        return revision;
    }

    /** Picks up edits made to the file while the game is running. */
    public static void reload() {
        if (configFile == null || !Settings.readable(configFile)) return;
        settings = Settings.load(configFile, LOGGER::warn);
        revision++;
    }

    public static void settingsChanged() {
        revision++;
        if (configFile != null) settings.save(configFile, LOGGER::warn);
    }

    /** True when the user wants us to stay quiet because one of {@code ids} is installed. */
    public static boolean yields(String... ids) {
        if (!settings.yieldToOtherMods) return false;
        for (String id : ids) {
            if (modLoaded.test(id)) return true;
        }
        return false;
    }

    // the Rebirth fork has its own mod id
    private static final String[] DYNAMIC_SURROUNDINGS = { "dsurround", "dsrebirth" };

    public static boolean steamOn() {
        return settings.steamEnabled && !yields(DYNAMIC_SURROUNDINGS);
    }

    public static boolean lavaJetsOn() {
        return settings.lavaJetsEnabled && !yields(DYNAMIC_SURROUNDINGS);
    }

    public static boolean waterfallSoundOn() {
        return settings.waterfallSoundEnabled && !yields(DYNAMIC_SURROUNDINGS);
    }

    public static boolean wavesOn() {
        return settings.wavesEnabled && !yields("waves");
    }

    public static boolean thunderOn() {
        return settings.thunderSoundsEnabled && !yields("immersivethunder", "immersivethunder_reforged");
    }
}
