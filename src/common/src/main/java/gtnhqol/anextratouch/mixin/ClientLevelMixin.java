package gtnhqol.anextratouch.mixin;

import gtnhqol.anextratouch.client.ClientHooks;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {

    @Inject(method = "unload", at = @At("RETURN"))
    private void anextratouch$unloaded(CallbackInfo info) {
        ClientHooks.terrainChanged();
    }
}
