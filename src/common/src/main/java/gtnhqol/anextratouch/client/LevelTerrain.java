package gtnhqol.anextratouch.client;

import gtnhqol.anextratouch.logic.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
//#if <=26.3
import net.minecraft.world.level.material.FlowingFluid;
//#endif
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

/** {@link Terrain} over a client level. */
final class LevelTerrain implements Terrain {

    private final Level level;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    LevelTerrain(Level level) {
        this.level = level;
    }

    @Override
    public boolean loaded(int x, int y, int z) {
        return level.getChunkSource().hasChunk(x >> 4, z >> 4);
    }

    private BlockState state(int x, int y, int z) {
        return level.getBlockState(pos.set(x, y, z));
    }

    private FluidState fluid(int x, int y, int z) {
        return level.getFluidState(pos.set(x, y, z));
    }

    @Override
    public boolean water(int x, int y, int z) {
        return loaded(x, y, z) && fluid(x, y, z).is(FluidTags.WATER);
    }

    @Override
    public boolean air(int x, int y, int z) {
        return loaded(x, y, z) && state(x, y, z).isAir();
    }

    @Override
    public boolean solid(int x, int y, int z) {
        if (!loaded(x, y, z)) return false;
        BlockState s = state(x, y, z);
        return !s.isAir() && s.getFluidState().isEmpty() && !s.getCollisionShape(level, pos).isEmpty();
    }

    @Override
    public boolean fallingWater(int x, int y, int z) {
        return water(x, y, z) && isFalling(fluid(x, y, z));
    }

    static boolean isFalling(FluidState f) {
        //#if <=26.3
        return !f.isSource() && f.hasProperty(FlowingFluid.FALLING) && f.getValue(FlowingFluid.FALLING);
        //#else
        return f.isFalling();
        //#endif
    }

    @Override
    public boolean waterSource(int x, int y, int z) {
        return water(x, y, z) && fluid(x, y, z).isSource();
    }

    @Override
    public boolean stillWater(int x, int y, int z) {
        if (!water(x, y, z)) return false;
        FluidState f = fluid(x, y, z);
        if (isFalling(f)) return false;
        Vec3 flow = f.getFlow(level, pos.set(x, y, z));
        return flow.x * flow.x + flow.z * flow.z < 1.0e-6;
    }
}
