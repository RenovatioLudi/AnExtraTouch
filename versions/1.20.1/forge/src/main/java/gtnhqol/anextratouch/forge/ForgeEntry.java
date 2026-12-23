package gtnhqol.anextratouch.forge;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.anextratouch.AnExtraTouch;
import gtnhqol.anextratouch.client.ClientHooks;
import gtnhqol.anextratouch.client.ConfigScreen;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.IExtensionPoint;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.NetworkConstants;

/** The Forge 1.20.1 entry point. On a dedicated server only trampling does anything. */
@Mod(AnExtraTouch.MODID)
public final class ForgeEntry {

    public ForgeEntry() {
        AnExtraTouch.init(FMLPaths.CONFIGDIR.get(), id -> ModList.get().isLoaded(id));
        // neither side needs the other to have the mod, so don't mark servers as incompatible in the list
        ModLoadingContext.get().registerExtensionPoint(IExtensionPoint.DisplayTest.class,
                () -> new IExtensionPoint.DisplayTest(() -> NetworkConstants.IGNORESERVERONLY, (version, isNetwork) -> true));
        if (FMLEnvironment.dist != Dist.CLIENT) return;
        Client.init(FMLJavaModLoadingContext.get().getModEventBus());
    }

    /** Kept in its own class so a server never loads the client classes it names. */
    private static final class Client {
        static void init(IEventBus modBus) {
            KeyMapping key = new KeyMapping(ClientHooks.KEY_SETTINGS, KeyConflictContext.IN_GAME,
                    InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(),
                    "key.categories." + AnExtraTouch.MODID);
            modBus.addListener((RegisterKeyMappingsEvent e) -> e.register(key));
            ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                    () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new ConfigScreen(parent)));
            ClientHooks.start(key);
            MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
                if (e.phase == TickEvent.Phase.END) ClientHooks.tick();
            });
        }
    }
}
