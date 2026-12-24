package gtnhqol.anextratouch.client;

import gtnhqol.anextratouch.AnExtraTouch;
//#if <=1.21.1
import net.minecraft.resources.ResourceLocation;
//#else
import net.minecraft.resources.Identifier;
//#endif

/** Resource ids, whose class was renamed after 1.21.1. */
final class Ids {

    private Ids() {
    }

    //#if 1.20.1
    static ResourceLocation mod(String path) {
        return new ResourceLocation(AnExtraTouch.MODID, path);
    }

    static ResourceLocation vanilla(String path) {
        return new ResourceLocation("minecraft", path);
    }

    static ResourceLocation nei(String path) {
        return new ResourceLocation("notenoughitems", path);
    }
    //#elif 1.21.1
    static ResourceLocation mod(String path) {
        return ResourceLocation.fromNamespaceAndPath(AnExtraTouch.MODID, path);
    }

    static ResourceLocation vanilla(String path) {
        return ResourceLocation.fromNamespaceAndPath("minecraft", path);
    }

    static ResourceLocation nei(String path) {
        return ResourceLocation.fromNamespaceAndPath("notenoughitems", path);
    }
    //#else
    static Identifier mod(String path) {
        return Identifier.fromNamespaceAndPath(AnExtraTouch.MODID, path);
    }

    static Identifier vanilla(String path) {
        return Identifier.fromNamespaceAndPath("minecraft", path);
    }

    static Identifier nei(String path) {
        return Identifier.fromNamespaceAndPath("notenoughitems", path);
    }
    //#endif
}
