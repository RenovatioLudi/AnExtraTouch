package gtnhqol.anextratouch.mixin;

import gtnhqol.anextratouch.client.ClientHooks;
import java.util.function.Consumer;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Screenshot.class)
public abstract class ScreenshotMixin {

    // the longest overload only, which the others end in: one sound per screenshot
    //#if <=1.21.1
    @ModifyVariable(method = "grab(Ljava/io/File;Ljava/lang/String;Lcom/mojang/blaze3d/pipeline/RenderTarget;Ljava/util/function/Consumer;)V",
            at = @At("HEAD"), argsOnly = true)
    //#else
    @ModifyVariable(method = "grab(Ljava/io/File;Ljava/lang/String;Lcom/mojang/blaze3d/pipeline/RenderTarget;ILjava/util/function/Consumer;)V",
            at = @At("HEAD"), argsOnly = true)
    //#endif
    private static Consumer<Component> anextratouch$sound(Consumer<Component> report) {
        return ClientHooks.screenshot(report);
    }
}
