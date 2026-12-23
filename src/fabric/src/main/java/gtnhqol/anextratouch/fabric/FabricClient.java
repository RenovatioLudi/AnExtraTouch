package gtnhqol.anextratouch.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.anextratouch.AnExtraTouch;
import gtnhqol.anextratouch.client.ClientHooks;
//#if >=26.1.2
import gtnhqol.anextratouch.client.Particles;
import gtnhqol.anextratouch.client.WaveGroup;
//#endif
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
//#if <=1.21.1
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
//#else
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.particle.v1.ParticleGroupRegistry;
import net.minecraft.resources.Identifier;
//#endif
import net.minecraft.client.KeyMapping;

/** The Fabric client entry point. */
public final class FabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        //#if <=1.21.1
        KeyMapping key = KeyBindingHelper.registerKeyBinding(new KeyMapping(ClientHooks.KEY_SETTINGS,
                InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(),
                "key.categories." + AnExtraTouch.MODID));
        //#elif <=26.2
        KeyMapping.Category category =
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath(AnExtraTouch.MODID, "main"));
        KeyMapping key = KeyMappingHelper.registerKeyMapping(new KeyMapping(ClientHooks.KEY_SETTINGS,
                InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category));
        //#else
        KeyMapping.Category category =
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath(AnExtraTouch.MODID, "main"));
        KeyMapping key = KeyMappingHelper.registerKeyMapping(new KeyMapping(ClientHooks.KEY_SETTINGS,
                InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), category));
        //#endif
        //#if >=26.1.2
        ParticleGroupRegistry.register(Particles.WAVES, WaveGroup::new);
        //#endif
        ClientHooks.start(key);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> ClientHooks.tick());
    }
}
