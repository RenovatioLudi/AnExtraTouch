package gtnhqol.anextratouch.neoforge;

import gtnhqol.anextratouch.AnExtraTouch;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;

/** The entry point of both sides. On a server only trampling does anything. */
@Mod(AnExtraTouch.MODID)
public final class NeoForgeCommon {

    public NeoForgeCommon() {
        AnExtraTouch.init(FMLPaths.CONFIGDIR.get(), id -> ModList.get().isLoaded(id));
    }
}
