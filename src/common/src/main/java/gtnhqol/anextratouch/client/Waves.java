package gtnhqol.anextratouch.client;

import gtnhqol.anextratouch.AnExtraTouch;
import gtnhqol.anextratouch.Settings;
import gtnhqol.anextratouch.logic.Coast;
import gtnhqol.anextratouch.logic.Wave;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.sounds.SoundSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Finds open water with a coast to roll towards and sends waves at it. */
final class Waves {

    private static final int MAX_WAVES = 96;
    private static final int MAX_SPAWNS_PER_TICK = 8;
    private static final int ATTEMPTS_PER_WAVE = 18;
    private static final int CACHE_TTL = 20 * 30;

    private record Cached(Coast.Shore shore, long tick) {
    }

    private static final Map<Long, Cached> SHORES = new HashMap<>();
    private static final List<WaveHandle> ALIVE = new ArrayList<>();
    private static final RandomSource RANDOM = RandomSource.create();
    private static final java.util.Random SPEEDS = new java.util.Random();
    private static double budget;
    private static int builtFor = -1;

    /** A wave on screen: the particle that draws it. */
    interface WaveHandle {
        boolean gone();

        void discard();
    }

    private Waves() {
    }

    static void clear() {
        ALIVE.forEach(WaveHandle::discard);
        ALIVE.clear();
        SHORES.clear();
        budget = 0;
    }

    /** The coastline may have moved, so every shore has to be looked for again. */
    static void forgetShores() {
        SHORES.clear();
    }

    static void tick(ClientLevel level, LocalPlayer player) {
        Settings s = AnExtraTouch.settings();
        if (builtFor != AnExtraTouch.revision()) {
            builtFor = AnExtraTouch.revision();
            clear();
        }
        if (!AnExtraTouch.wavesOn()) {
            clear();
            return;
        }
        ALIVE.removeIf(WaveHandle::gone);
        if (s.waveSpawnFrequency <= 0 || s.waveSpawnAmount <= 0 || level.getGameTime() % s.waveSpawnFrequency != 0) {
            return;
        }
        budget += s.waveSpawnAmount;
        int count = Mth.floor(budget);
        budget -= count;
        if (RANDOM.nextDouble() < budget) {
            count++;
            budget = 0;
        }
        count = Math.min(count, MAX_SPAWNS_PER_TICK);
        LevelTerrain terrain = new LevelTerrain(level);
        int spawned = 0;
        for (int i = 0; i < count * ATTEMPTS_PER_WAVE && spawned < count; i++) {
            if (spawn(level, player, terrain, s)) spawned++;
        }
        while (ALIVE.size() > MAX_WAVES) ALIVE.remove(0).discard();
        if (SHORES.size() > 4096) SHORES.clear();
    }

    private static boolean spawn(ClientLevel level, LocalPlayer player, LevelTerrain terrain, Settings s) {
        double radius = Math.min(Math.max(8, s.waveSpawnDistance),
                Math.max(2, Minecraft.getInstance().options.renderDistance().get()) * 16);
        double angle = RANDOM.nextDouble() * Math.PI * 2;
        double distance = Math.sqrt(RANDOM.nextDouble()) * radius;
        int x = Mth.floor(player.getX() + Math.cos(angle) * distance);
        int z = Mth.floor(player.getZ() + Math.sin(angle) * distance);
        if (!inView(player, x + 0.5, z + 0.5, s.waveSpawningFOVLimit)) return false;
        if (!level.getChunkSource().hasChunk(x >> 4, z >> 4)) return false;
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        Holder<Biome> biome = level.getBiome(new BlockPos(x, top, z));
        if (!biomeAllowed(biome, s.waveBiomes) || biomeAllowed(biome, s.waveBiomeBlacklist)) return false;
        int y = Integer.MIN_VALUE;
        for (int at = top; at >= top - 24; at--) {
            if (Coast.surfaceWater(terrain, x, at, z)) {
                y = at;
                break;
            }
        }
        if (y == Integer.MIN_VALUE) return false;
        BlockPos pos = new BlockPos(x, y, z);
        double surface = y + level.getFluidState(pos).getHeight(level, pos);

        Cached cached = SHORES.get(pos.asLong());
        long now = level.getGameTime();
        if (cached == null || now - cached.tick() > CACHE_TTL) {
            cached = new Cached(Coast.nearest(terrain, x, y, z, s.waveSearchDistance), now);
            SHORES.put(pos.asLong(), cached);
        }
        Coast.Shore shore = cached.shore();
        if (shore == null || shore.distance() < s.waveSpawnDistanceFromShoreMin
                || shore.distance() > s.waveSpawnDistanceFromShoreMax) {
            return false;
        }
        int size = Coast.size(shore.distance(), Coast.surroundingWater(terrain, x, y, z));
        ALIVE.add(Particles.wave(level, new Wave(x, y, z, surface, shore, size, s.waveScale, SPEEDS)));
        return true;
    }

    private static boolean inView(LocalPlayer player, double x, double z, int limit) {
        if (limit >= 360) return true;
        float yaw = (float) (Math.atan2(z - player.getZ(), x - player.getX()) * 180 / Math.PI) - 90;
        return Math.abs(Mth.wrapDegrees(yaw - player.getYRot())) <= limit * 0.5f;
    }

    private static boolean biomeAllowed(Holder<Biome> biome, String[] entries) {
        for (String entry : entries) {
            if (entry.equals("*")) return true;
            boolean tag = entry.startsWith("#");
            String name = tag ? entry.substring(1) : entry;
            String id = name.indexOf(':') < 0 ? "minecraft:" + name : name;
            if (tag) {
                if (biome.tags().anyMatch(t -> tagName(t).equals(id))) return true;
            } else if (biome.unwrapKey().map(k -> keyName(k).equals(id)).orElse(false)) {
                return true;
            }
        }
        return false;
    }

    private static String tagName(TagKey<Biome> tag) {
        return tag.location().toString();
    }

    private static String keyName(net.minecraft.resources.ResourceKey<Biome> key) {
        //#if <=1.21.1
        return key.location().toString();
        //#else
        return key.identifier().toString();
        //#endif
    }

    /** The breaking sound, once per wave. */
    static void breaking(Wave wave, ClientLevel level) {
        Settings s = AnExtraTouch.settings();
        if (wave.playedSound || s.waveVolume <= 0) return;
        if (RANDOM.nextInt(Math.min(s.waveBreakingSoundChance, Integer.MAX_VALUE - 1) + 1) != 0) return;
        float volume = wave.soundVolume(s.waveVolume, level.getRainLevel(1), level.getThunderLevel(1),
                RANDOM.nextFloat());
        double range = s.waveSoundRange > 0 ? s.waveSoundRange : 16 * Math.max(1, volume);
        Sounds.play(new FadingSound(Sounds.event("waves.waves_breaking"), SoundSource.AMBIENT, volume, 0.7f + RANDOM.nextFloat() * 0.8f,
                wave.x, wave.y, wave.z, range, false, 0));
        wave.playedSound = true;
    }
}
