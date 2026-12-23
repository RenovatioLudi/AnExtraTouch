package gtnhqol.anextratouch.neoforge;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.anextratouch.AnExtraTouch;
import gtnhqol.anextratouch.client.ClientHooks;
import gtnhqol.anextratouch.client.ConfigScreen;
//#if >=26.1.2
import gtnhqol.anextratouch.client.Particles;
import gtnhqol.anextratouch.client.WaveGroup;
//#endif
import net.minecraft.client.KeyMapping;
//#if >=26.1.2
import net.minecraft.resources.Identifier;
//#endif
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
//#if >=26.1.2
import net.neoforged.neoforge.client.event.RegisterParticleGroupsEvent;
//#endif
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;

/** The NeoForge client entry point. */
@Mod(value = AnExtraTouch.MODID, dist = Dist.CLIENT)
public final class NeoForgeClient {

    public NeoForgeClient(IEventBus modBus, ModContainer container) {
        //#if <=1.21.1
        String category = "key.categories." + AnExtraTouch.MODID;
        //#else
        KeyMapping.Category category =
                new KeyMapping.Category(Identifier.fromNamespaceAndPath(AnExtraTouch.MODID, "main"));
        //#endif
        //#if <=26.2
        KeyMapping key = new KeyMapping(ClientHooks.KEY_SETTINGS, KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category);
        //#else
        KeyMapping key = new KeyMapping(ClientHooks.KEY_SETTINGS, KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), category);
        //#endif
        modBus.addListener((RegisterKeyMappingsEvent e) -> {
            //#if >=26.1.2
            e.registerCategory(category);
            //#endif
            e.register(key);
        });
        //#if >=26.1.2
        modBus.addListener((RegisterParticleGroupsEvent e) -> e.register(Particles.WAVES, WaveGroup::new));
        //#endif
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new ConfigScreen(parent));
        ClientHooks.start(key);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> ClientHooks.tick());
    }
}
