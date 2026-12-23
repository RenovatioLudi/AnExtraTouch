package gtnhqol.anextratouch.client;

import gtnhqol.anextratouch.AnExtraTouch;
import gtnhqol.anextratouch.Settings;
import gtnhqol.anextratouch.logic.Cascade;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

/** The looping sound at the nearest waterfalls. */
final class Waterfalls {

    /** Chunk columns looked through per tick. */
    private static final int COLUMNS_PER_TICK = 4;

    private record Target(long key, int strength, double x, double y, double z, double distanceSq) {
    }

    /** chunk key to (block key to strength) */
    private static final Map<Long, Map<Long, Integer>> CASCADES = new HashMap<>();
    private static final Map<Long, FadingSound> PLAYING = new HashMap<>();
    private static final RandomSource RANDOM = RandomSource.create();
    private static int cursor;

    private Waterfalls() {
    }

    static void clear() {
        CASCADES.clear();
        stopAll();
        cursor = 0;
    }

    static void stopAll() {
        PLAYING.values().forEach(FadingSound::end);
        PLAYING.clear();
    }

    static void tick(ClientLevel level, Vec3 viewer) {
        Settings s = AnExtraTouch.settings();
        if (!AnExtraTouch.waterfallSoundOn() || s.waterfallSoundVolume <= 0) {
            clear();
            return;
        }
        //#if <=1.21.1
        // with the slider at 0 the game drops a loop without saying so; start them afresh when it comes back
        if (Minecraft.getInstance().options.getSoundSourceVolume(SoundSource.AMBIENT) <= 0) {
            stopAll();
            return;
        }
        //#endif
        // 0 means the game's own reach for a sound of this volume
        double range = s.waterfallSoundRange > 0 ? s.waterfallSoundRange
                : 16 * Math.max(1, s.waterfallSoundVolume * 1.35);
        int reach = Mth.ceil(range / 16.0);
        int cx = Mth.floor(viewer.x) >> 4;
        int cz = Mth.floor(viewer.z) >> 4;
        int side = reach * 2 + 1;
        LevelTerrain terrain = new LevelTerrain(level);
        for (int i = 0; i < COLUMNS_PER_TICK; i++) {
            int index = Math.floorMod(cursor++, side * side);
            scan(level, terrain, cx + index % side - reach, cz + index / side - reach, viewer.y, range);
        }
        CASCADES.keySet().removeIf(key -> Math.abs((int) (key >> 32) - cx) > reach
                || Math.abs((int) key.longValue() - cz) > reach);

        List<Target> targets = new ArrayList<>();
        for (Map<Long, Integer> column : CASCADES.values()) {
            for (Map.Entry<Long, Integer> e : column.entrySet()) {
                if (e.getValue() < s.waterfallSoundCutoff) continue;
                BlockPos p = BlockPos.of(e.getKey());
                double x = p.getX() + 0.5, y = p.getY() + 0.35, z = p.getZ() + 0.5;
                double d = viewer.distanceToSqr(x, y, z);
                if (d <= range * range) targets.add(new Target(e.getKey(), e.getValue(), x, y, z, d));
            }
        }
        targets.sort(Comparator.comparingDouble(Target::distanceSq));

        Map<Long, Target> keep = new HashMap<>();
        for (Target t : targets) {
            if (keep.size() >= Cascade.MAX_SOUNDS) break;
            // the column scan is slow to notice a fall that stopped, so look again at the ones being heard
            BlockPos p = BlockPos.of(t.key());
            int now = Cascade.strength(terrain, p.getX(), p.getY(), p.getZ());
            if (now <= 0 || now < s.waterfallSoundCutoff) continue;
            keep.put(t.key(), new Target(t.key(), now, t.x(), t.y(), t.z(), t.distanceSq()));
        }
        for (Iterator<Map.Entry<Long, FadingSound>> it = PLAYING.entrySet().iterator(); it.hasNext();) {
            Map.Entry<Long, FadingSound> e = it.next();
            // a sound reload drops it from the game, and then it has to be started again
            if (!keep.containsKey(e.getKey()) || e.getValue().isStopped()
                    || !Minecraft.getInstance().getSoundManager().isActive(e.getValue())) {
                e.getValue().end();
                it.remove();
            }
        }
        for (Target t : keep.values()) {
            float volume = Cascade.volume(t.strength(), s.waterfallSoundVolume);
            FadingSound sound = PLAYING.get(t.key());
            if (sound != null) {
                sound.update(volume, range);
                continue;
            }
            float pitch = 1 + 0.2f * (RANDOM.nextFloat() - RANDOM.nextFloat());
            sound = new FadingSound(Sounds.event("waterfall." + Cascade.variant(t.strength())), SoundSource.AMBIENT,
                    volume, pitch, t.x(), t.y(), t.z(), range, true, 50f);
            PLAYING.put(t.key(), sound);
            Sounds.play(sound);
            ClientHooks.spread(sound);
        }
    }

    private static boolean falling(BlockState state) {
        FluidState fluid = state.getFluidState();
        return fluid.is(FluidTags.WATER) && LevelTerrain.isFalling(fluid);
    }

    private static void scan(ClientLevel level, LevelTerrain terrain, int cx, int cz, double y, double range) {
        long key = ((long) cx << 32) | (cz & 0xFFFFFFFFL);
        LevelChunk chunk = level.getChunkSource().getChunk(cx, cz, false);
        if (chunk == null) {
            CASCADES.remove(key);
            return;
        }
        Map<Long, Integer> found = new HashMap<>();
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            int baseY = level.getSectionYFromSectionIndex(i) << 4;
            if (baseY > y + range || baseY + 16 < y - range) continue;
            LevelChunkSection section = sections[i];
            // the section's list of block states answers this without looking at its 4096 blocks
            if (section.hasOnlyAir() || !section.maybeHas(Waterfalls::falling)) continue;
            for (int ly = 0; ly < 16; ly++) {
                for (int lz = 0; lz < 16; lz++) {
                    for (int lx = 0; lx < 16; lx++) {
                        if (!falling(section.getBlockState(lx, ly, lz))) continue;
                        int x = (cx << 4) + lx, by = baseY + ly, z = (cz << 4) + lz;
                        int strength = Cascade.strength(terrain, x, by, z);
                        if (strength > 0) found.put(BlockPos.asLong(x, by, z), strength);
                    }
                }
            }
        }
        if (found.isEmpty()) CASCADES.remove(key);
        else CASCADES.put(key, found);
    }
}
