package gtnhqol.anextratouch.fabric;

import gtnhqol.anextratouch.AnExtraTouch;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;

/** The entry point of both sides. On a server only trampling does anything. */
public final class FabricEntry implements ModInitializer {

    @Override
    public void onInitialize() {
        AnExtraTouch.init(FabricLoader.getInstance().getConfigDir(), id -> FabricLoader.getInstance().isModLoaded(id));
    }
}
