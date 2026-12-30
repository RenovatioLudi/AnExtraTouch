package gtnhqol.anextratouch.client;

import gtnhqol.anextratouch.AnExtraTouch;
import gtnhqol.anextratouch.Settings;
import gtnhqol.anextratouch.logic.Wetness;
import java.util.Arrays;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Creatures that have been in water or rain drip for a while. */
final class WetDrips {

    /** Drips further than this can't be seen. */
    private static final double RANGE_SQ = 64 * 64;

    private static final class State {
        final Wetness wetness = new Wetness();
        int colour = -1;
    }

    private static final Map<LivingEntity, State> STATES = new WeakHashMap<>();
    private static final RandomSource RANDOM = RandomSource.create();

    private WetDrips() {
    }

    static void clear() {
        STATES.clear();
    }

    static void tick(ClientLevel level, Vec3 viewer) {
        Settings s = AnExtraTouch.settings();
        if (!s.wetParticlesEnabled) {
            STATES.clear();
            return;
        }
        for (Entity entity : level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity living) || entity.distanceToSqr(viewer) > RANGE_SQ) continue;
            // neither spectators nor armour stands existed in 1.7.10
            if (entity.isSpectator() || entity instanceof ArmorStand) continue;
            boolean listed = Arrays.asList(s.wetnessEntityBlacklist)
                    .contains(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString());
            if (listed == s.wetnessEntityListIsBlacklist) continue;
            tick(level, living, s);
        }
    }

    private static void tick(ClientLevel level, LivingEntity entity, Settings s) {
        boolean inWater = inWater(level, entity.getBoundingBox());
        boolean inRain = s.wetnessRainEnabled && (level.isRainingAt(entity.blockPosition())
                || level.isRainingAt(BlockPos.containing(entity.getX(), entity.getBoundingBox().maxY, entity.getZ())));
        State state = STATES.get(entity);
        if (state == null) {
            // don't keep a record for every dry creature
            if (!inWater && !inRain) return;
            state = new State();
            STATES.put(entity, state);
        }
        state.wetness.tick(inWater, inRain, entity.isOnFire(), s.wetnessDuration);
        if (inWater || inRain) state.colour = BiomeColors.getAverageWaterColor(level, entity.blockPosition());
        if (inWater || !state.wetness.drips(level.getGameTime(), s.wetnessDuration, s.wetnessParticleDensity)) return;
        AABB box = entity.getBoundingBox();
        int colour = state.colour >= 0 ? state.colour
                : BiomeColors.getAverageWaterColor(level, entity.blockPosition());
        Particles.drip(level, Mth.lerp(RANDOM.nextDouble(), box.minX, box.maxX),
                Mth.lerp(RANDOM.nextDouble(), box.minY, box.maxY),
                Mth.lerp(RANDOM.nextDouble(), box.minZ, box.maxZ), colour);
    }

    /** Water (not lava) reaching the middle part of the body, as 1.7.10 tests it. */
    private static boolean inWater(ClientLevel level, AABB bb) {
        AABB box = new AABB(bb.minX + 0.001, bb.minY + 0.401, bb.minZ + 0.001, bb.maxX - 0.001, bb.maxY - 0.401,
                bb.maxZ - 0.001);
        if (bb.maxY - bb.minY <= 0.802) return false;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = Mth.floor(box.minX); x <= Mth.floor(box.maxX); x++) {
            for (int y = Mth.floor(box.minY); y <= Mth.floor(box.maxY); y++) {
                for (int z = Mth.floor(box.minZ); z <= Mth.floor(box.maxZ); z++) {
                    var fluid = level.getFluidState(pos.set(x, y, z));
                    if (fluid.is(FluidTags.WATER) && y + fluid.getHeight(level, pos) >= box.minY) return true;
                }
            }
        }
        return false;
    }
}
