/*
 * Steam and jet behaviour adapted from Dynamic Surroundings, MIT, Copyright (c) 2018 OreCruncher, Abastro,
 * as An Extra Touch carries it.
 */
package gtnhqol.anextratouch.client;

import gtnhqol.anextratouch.AnExtraTouch;
import gtnhqol.anextratouch.Blocks;
import gtnhqol.anextratouch.Settings;
import gtnhqol.anextratouch.logic.Thermal;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Steam over heated water and jets over lava, found by sweeping the blocks around the camera. */
final class ThermalFx {

    private static final class Jet {
        int ticksLeft;
        final boolean lava;

        Jet(int ticksLeft, boolean lava) {
            this.ticksLeft = ticksLeft;
            this.lava = lava;
        }
    }

    private static final Thermal CACHE = new Thermal();
    private static final Map<Long, Jet> JETS = new LinkedHashMap<>();
    private static final RandomSource RANDOM = RandomSource.create();
    private static Blocks steam, heat, lava;
    private static int builtFor = -1;
    private static long cursor;
    private static int tick;

    private ThermalFx() {
    }

    static void clear() {
        CACHE.sources.clear();
        JETS.clear();
        cursor = 0;
        tick = 0;
    }

    static void tick(ClientLevel level, Vec3 viewer, int particles) {
        Settings s = AnExtraTouch.settings();
        if (builtFor != AnExtraTouch.revision()) {
            builtFor = AnExtraTouch.revision();
            steam = new Blocks(s.steamSourceBlocks);
            heat = new Blocks(s.steamHeatBlocks);
            lava = new Blocks(s.lavaJetSourceBlocks);
            clear();
        }
        boolean steamOn = AnExtraTouch.steamOn();
        boolean jetsOn = AnExtraTouch.lavaJetsOn();
        if (!steamOn && !jetsOn) {
            clear();
            return;
        }
        // Minimal particles: nothing; Decreased: half
        if (particles >= 2) return;
        tick++;
        double range = s.thermalEffectRange;
        for (Iterator<Map.Entry<Long, Thermal.Source>> it = CACHE.sources.entrySet().iterator(); it.hasNext();) {
            Map.Entry<Long, Thermal.Source> e = it.next();
            Thermal.Source source = e.getValue();
            if (source.distanceSq(viewer.x, viewer.y, viewer.z) > range * range || !loaded(level, source.x, source.z)) {
                JETS.remove(e.getKey());
                it.remove();
            }
        }
        scan(level, viewer, s, steamOn, jetsOn);
        int budget = particles == 1 ? Thermal.MAX_PARTICLES / 2 : Thermal.MAX_PARTICLES;
        budget = jets(level, viewer, s, jetsOn, budget);
        if (steamOn) steam(level, s, budget);
    }

    private static boolean loaded(ClientLevel level, int x, int z) {
        return level.getChunkSource().hasChunk(x >> 4, z >> 4);
    }

    private static void scan(ClientLevel level, Vec3 viewer, Settings s, boolean steamOn, boolean jetsOn) {
        int range = s.thermalEffectRange;
        int side = range * 2 + 1;
        long volume = (long) side * side * side;
        int baseX = Mth.floor(viewer.x) - range;
        int baseY = Mth.floor(viewer.y) - range;
        int baseZ = Mth.floor(viewer.z) - range;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < Thermal.SCAN_BUDGET; i++) {
            long index = cursor++ % volume;
            int x = baseX + (int) (index % side);
            index /= side;
            int z = baseZ + (int) (index % side);
            int y = baseY + (int) (index / side);
            double dx = viewer.x - (x + 0.5), dy = viewer.y - (y + 0.5), dz = viewer.z - (z + 0.5);
            if (dx * dx + dy * dy + dz * dz > (double) range * range) continue;
            if (level.isOutsideBuildHeight(pos.set(x, y, z)) || !loaded(level, x, z)) continue;
            long key = pos.asLong();
            Thermal.Source source = classify(level, x, y, z, steamOn, jetsOn);
            if (source == null) {
                if (CACHE.sources.remove(key) != null) JETS.remove(key);
                continue;
            }
            Long gone = CACHE.offer(key, source, s.thermalEffectMaxSources, viewer.x, viewer.y, viewer.z);
            if (gone != null) JETS.remove(gone);
        }
    }

    private static Thermal.Source classify(ClientLevel level, int x, int y, int z, boolean steamOn, boolean jetsOn) {
        BlockPos pos = new BlockPos(x, y, z);
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return null;
        boolean isSteam = steamOn && steam.matches(state);
        boolean isLava = jetsOn && lava.matches(state);
        if ((!isSteam && !isLava) || !level.getBlockState(pos.above()).isAir()) return null;
        boolean solid = state.getFluidState().isEmpty();
        if (isSteam && heated(level, pos)) {
            return new Thermal.Source(true, solid, 1, surface(level, pos, state), x, y, z);
        }
        if (isLava) {
            int strength = solid ? (state.isFaceSturdy(level, pos, Direction.UP) ? 2 : 1) : depth(level, pos);
            return new Thermal.Source(false, solid, strength, surface(level, pos, state), x, y, z);
        }
        return null;
    }

    private static boolean heated(ClientLevel level, BlockPos pos) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    p.set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
                    if (heat.matches(level.getBlockState(p))) return true;
                }
            }
        }
        return false;
    }

    private static int depth(ClientLevel level, BlockPos top) {
        BlockState first = level.getBlockState(top);
        int depth = 1;
        for (; depth < 10; depth++) {
            BlockState below = level.getBlockState(top.below(depth));
            if (below.getFluidState().isEmpty() || (!below.is(first.getBlock()) && !lava.matches(below))) break;
        }
        return depth;
    }

    /** How far above the block's floor the particles start. */
    private static double surface(ClientLevel level, BlockPos pos, BlockState state) {
        FluidState fluid = state.getFluidState();
        if (!fluid.isEmpty()) return fluid.getHeight(level, pos) + 0.1;
        if (state.hasProperty(BlockStateProperties.LEVEL_CAULDRON)) {
            return (6 + 3 * state.getValue(BlockStateProperties.LEVEL_CAULDRON)) / 16.0 + 0.02;
        }
        VoxelShape shape = state.getShape(level, pos);
        double top = shape.isEmpty() ? 0 : shape.max(Direction.Axis.Y);
        return Math.max(0, Math.min(1.5, top)) + 0.02;
    }

    private static void steam(ClientLevel level, Settings s, int budget) {
        if (steam.isEmpty() || heat.isEmpty()) return;
        List<Long> keys = new ArrayList<>();
        for (Map.Entry<Long, Thermal.Source> e : CACHE.sources.entrySet()) {
            if (e.getValue().steam) keys.add(e.getKey());
        }
        int count = keys.size();
        int start = count == 0 ? 0 : tick % count;
        for (int offset = 0; offset < count && budget > 0; offset++) {
            Long key = keys.get((start + offset) % count);
            Thermal.Source source = CACHE.sources.get(key);
            if (source == null) continue;
            Thermal.Source valid = classify(level, source.x, source.y, source.z, true, false);
            if (valid == null || !valid.steam) {
                CACHE.sources.remove(key);
                continue;
            }
            source.height = valid.height;
            double expected = s.steamParticleDensity / 3.0;
            int emissions = (int) expected;
            if (RANDOM.nextDouble() < expected - emissions) emissions++;
            while (emissions-- > 0 && budget > 0) {
                // stay inside a cauldron's opening
                double spread = source.solid ? 0.2 : 0.4;
                Particles.steam(level,
                        source.x + 0.5 + (RANDOM.nextDouble() - RANDOM.nextDouble()) * spread,
                        source.y + source.height,
                        source.z + 0.5 + (RANDOM.nextDouble() - RANDOM.nextDouble()) * spread,
                        source.solid);
                budget--;
            }
        }
    }

    private static int jets(ClientLevel level, Vec3 viewer, Settings s, boolean jetsOn, int budget) {
        if (!jetsOn) {
            JETS.clear();
            return budget;
        }
        for (Iterator<Map.Entry<Long, Jet>> it = JETS.entrySet().iterator(); it.hasNext();) {
            Map.Entry<Long, Jet> e = it.next();
            Thermal.Source source = CACHE.sources.get(e.getKey());
            Jet jet = e.getValue();
            if (source == null || source.steam || --jet.ticksLeft <= 0) {
                it.remove();
                continue;
            }
            Thermal.Source valid = classify(level, source.x, source.y, source.z, false, true);
            if (valid == null) {
                it.remove();
                CACHE.sources.remove(e.getKey());
                continue;
            }
            source.strength = valid.strength;
            source.height = valid.height;
            if (budget > 0 && tick % Thermal.JET_INTERVAL == 0) {
                particle(level, source, jet.lava);
                budget--;
            }
        }
        for (Map.Entry<Long, Thermal.Source> e : CACHE.sources.entrySet()) {
            if (JETS.size() >= Thermal.MAX_JETS) break;
            Thermal.Source source = e.getValue();
            if (source.steam || JETS.containsKey(e.getKey()) || RANDOM.nextDouble() >= s.lavaJetChance) continue;
            Thermal.Source valid = classify(level, source.x, source.y, source.z, false, true);
            if (valid == null) continue;
            source.strength = valid.strength;
            source.height = valid.height;
            int duration = (RANDOM.nextInt(Math.max(1, source.strength)) + 2) * 20;
            JETS.put(e.getKey(), new Jet(duration, !source.solid && RANDOM.nextInt(3) == 0));
            if (source.strength > 1 && s.lavaJetSoundVolume > 0) {
                SoundEvent fire = SoundEvents.FIRE_AMBIENT;
                Sounds.play(Sounds.at(fire, SoundSource.BLOCKS, (float) s.lavaJetSoundVolume,
                        0.8f + RANDOM.nextFloat() * 0.4f, source.x + 0.5, source.y + source.height, source.z + 0.5));
            }
        }
        return budget;
    }

    private static void particle(ClientLevel level, Thermal.Source source, boolean lavaDrop) {
        double x = source.x + 0.5 + (RANDOM.nextDouble() - 0.5) * 0.35;
        double y = source.y + source.height + 0.02;
        double z = source.z + 0.5 + (RANDOM.nextDouble() - 0.5) * 0.35;
        double rise = Math.max(0.1, source.strength / 10.0);
        if (lavaDrop) Particles.lava(level, x, y, z, rise);
        else Particles.flame(level, x, y, z, rise, (float) Math.max(0.5, source.strength / 3.0));
    }
}
