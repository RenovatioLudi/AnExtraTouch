package gtnhqol.anextratouch.mixin;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
//#if 1.20.1
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import gtnhqol.anextratouch.client.CameraShake;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#endif

/** 1.20.1 builds the view from the camera's pitch and yaw only, so the roll is added here. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    //#if 1.20.1

    @Inject(method = "renderLevel", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/Camera;setup(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;ZZF)V"))
    private void anextratouch$roll(float partial, long finishBy, PoseStack view, CallbackInfo ci) {
        float roll = CameraShake.roll();
        if (roll != 0) view.mulPose(Axis.ZP.rotationDegrees(roll));
    }
    //#endif
}
