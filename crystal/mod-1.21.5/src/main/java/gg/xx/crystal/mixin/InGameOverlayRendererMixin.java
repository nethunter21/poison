package gg.xx.crystal.mixin;

import gg.xx.crystal.module.Modules;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Low Fire. */
@Mixin(InGameOverlayRenderer.class)
public class InGameOverlayRendererMixin {
    @Inject(method = "renderFireOverlay", at = @At("HEAD"))
    private static void xx$fireStart(MatrixStack m, VertexConsumerProvider v, CallbackInfo ci) {
        m.push();
        if (Modules.LOW_FIRE.on()) m.translate(0, -Modules.LOW_FIRE_HEIGHT.f(), 0);
    }

    @Inject(method = "renderFireOverlay", at = @At("RETURN"))
    private static void xx$fireEnd(MatrixStack m, VertexConsumerProvider v, CallbackInfo ci) { m.pop(); }
}
