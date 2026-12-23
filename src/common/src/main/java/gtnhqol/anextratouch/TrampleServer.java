package gtnhqol.anextratouch;

import gtnhqol.anextratouch.logic.Trampling;
import java.util.Arrays;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

/** Server side of trampling: plants walked through a few times break. */
public final class TrampleServer {

    private static final class LevelData {
        final Trampling tracker = new Trampling();
        long lastSweep;
    }

    private static final Map<ServerLevel, LevelData> LEVELS = new WeakHashMap<>();
    private static int builtFor = -1;
    private static Blocks blocks;

    private TrampleServer() {
    }

    /** Called when a creature on the server has moved into another block. */
    public static void entered(ServerLevel level, LivingEntity entity, BlockPos pos) {
        if (entity.isSpectator()) return;
        Settings s = AnExtraTouch.settings();
        if (builtFor != AnExtraTouch.revision()) {
            builtFor = AnExtraTouch.revision();
            blocks = new Blocks(s.tramplingBlocks);
        }
        if (!blocks.matches(level.getBlockState(pos))) return;
        String type = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
        boolean listed = Arrays.asList(s.tramplingEntityList).contains(type);
        if (listed == s.tramplingEntityListIsBlacklist) return;
        LevelData data = LEVELS.computeIfAbsent(level, l -> new LevelData());
        long time = level.getGameTime();
        if (time - data.lastSweep >= 1200) {
            data.lastSweep = time;
            data.tracker.sweep(time, s.tramplingForgetTime);
        }
        if (data.tracker.pass(pos.asLong(), time, s.tramplingMinPasses, s.tramplingMaxPasses, s.tramplingForgetTime)) {
            level.destroyBlock(pos, true, entity);
        }
    }
}
