package gtnhqol.anextratouch.mixin;

import gtnhqol.anextratouch.AnExtraTouch;
import gtnhqol.anextratouch.TrampleServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @Unique
    private long anextratouch$block = Long.MIN_VALUE;

    @Inject(method = "tick", at = @At("TAIL"))
    private void anextratouch$trample(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!AnExtraTouch.settings().tramplingEnabled || !(self.level() instanceof ServerLevel level)) return;
        BlockPos pos = self.blockPosition();
        if (pos.asLong() == anextratouch$block) return;
        anextratouch$block = pos.asLong();
        TrampleServer.entered(level, self, pos);
    }

    // entity event 60 is the server saying the death animation is over
    @Inject(method = "handleEntityEvent", at = @At("HEAD"))
    private void anextratouch$poof(byte event, CallbackInfo ci) {
        if (event == 60) AnExtraTouch.deathPoof.accept((LivingEntity) (Object) this);
    }
}
