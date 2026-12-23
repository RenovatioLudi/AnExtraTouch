/*
 * The way the offsets are added to the camera follows Camera Overhaul by Mirsario (GPL-3.0).
 */
package gtnhqol.anextratouch.mixin;

import gtnhqol.anextratouch.client.CameraShake;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
//#if <=1.21.1
import net.minecraft.world.level.BlockGetter;
//#endif
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow private float xRot;
    @Shadow private float yRot;
    @Shadow @Final private Quaternionf rotation;
    @Shadow @Final private Vector3f forwards;
    @Shadow @Final private Vector3f up;
    @Shadow @Final private Vector3f left;
    //#if >=26.1.2
    @Shadow private int matrixPropertiesDirty;
    @Shadow private Entity entity;
    //#endif

    //#if <=1.21.1
    @Inject(method = "setup", at = @At("RETURN"))
    private void anextratouch$shake(BlockGetter level, Entity entity, boolean detached, boolean mirrored,
            float partial, CallbackInfo ci) {
        anextratouch$apply(entity);
    }
    //#else
    @Inject(method = "alignWithEntity", at = @At("RETURN"))
    private void anextratouch$shake(float partial, CallbackInfo ci) {
        anextratouch$apply(entity);
    }
    //#endif

    // the view turns, the hand doesn't: it is drawn without the camera's rotation
    @Unique
    private void anextratouch$apply(Entity viewer) {
        CameraShake.frame(viewer);
        float pitch = CameraShake.pitch();
        float yaw = CameraShake.yaw();
        float roll = CameraShake.roll();
        if (pitch == 0 && yaw == 0 && roll == 0) return;
        xRot += pitch;
        yRot += yaw;
        rotation.premul(new Quaternionf().rotationAxis((float) Math.toRadians(yaw), 0, -1, 0));
        //#if 1.20.1
        // the camera looks along +Z here, and roll is added by GameRendererMixin
        rotation.rotateX((float) Math.toRadians(pitch));
        forwards.set(0, 0, 1).rotate(rotation);
        up.set(0, 1, 0).rotate(rotation);
        left.set(1, 0, 0).rotate(rotation);
        //#else
        rotation.rotateX((float) Math.toRadians(-pitch));
        rotation.rotateZ((float) Math.toRadians(-roll));
        forwards.set(0, 0, -1).rotate(rotation);
        up.set(0, 1, 0).rotate(rotation);
        left.set(-1, 0, 0).rotate(rotation);
        //#endif
        //#if >=26.1.2
        matrixPropertiesDirty |= 3;
        //#endif
    }
}
