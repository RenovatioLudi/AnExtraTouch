package gtnhqol.anextratouch.mixin;

import gtnhqol.anextratouch.client.Sounds;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(SoundEngine.class)
public abstract class SoundEngineMixin {

    @ModifyVariable(method = "play", at = @At("HEAD"), argsOnly = true)
    private SoundInstance anextratouch$replace(SoundInstance sound) {
        return Sounds.replace(sound);
    }
}
