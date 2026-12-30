package gtnhqol.anextratouch.mixin;

import gtnhqol.anextratouch.client.ClientHooks;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunk.class)
public abstract class LevelChunkMixin {

    @Shadow
    public abstract Level getLevel();

    // a return of null means the block was already that
    @Inject(method = "setBlockState", at = @At("RETURN"))
    private void anextratouch$changed(CallbackInfoReturnable<BlockState> info) {
        if (info.getReturnValue() != null && getLevel().isClientSide()) ClientHooks.terrainChanged();
    }

    @Inject(method = "replaceWithPacketData", at = @At("RETURN"))
    private void anextratouch$filled(CallbackInfo info) {
        if (getLevel().isClientSide()) ClientHooks.terrainChanged();
    }
}
