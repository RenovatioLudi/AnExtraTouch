package gtnhqol.anextratouch;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** A list of block ids from the settings; "id[lit]" matches only the lit block. */
public final class Blocks {

    private static final Map<Block, String> IDS = new IdentityHashMap<>();

    /** id to "lit only" */
    private final Map<String, Boolean> entries = new HashMap<>();

    public Blocks(String[] specs) {
        for (String spec : specs) {
            boolean lit = spec.endsWith("[lit]");
            String id = lit ? spec.substring(0, spec.length() - 5) : spec;
            if (id.indexOf(':') < 0) id = "minecraft:" + id;
            entries.merge(id, lit, (a, b) -> a && b);
        }
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    public boolean matches(BlockState state) {
        Boolean lit = entries.get(id(state.getBlock()));
        if (lit == null) return false;
        return !lit || (state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT));
    }

    public static synchronized String id(Block block) {
        return IDS.computeIfAbsent(block, b -> BuiltInRegistries.BLOCK.getKey(b).toString());
    }
}
