package gg.poison.client.mixin;

import gg.poison.client.render.Sky;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Fog;
import net.minecraft.client.render.SkyRendering;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Custom Sky: replaces the overworld sky gradient, sun/moon/stars and dark sky with the POISON dome. */
@Mixin(SkyRendering.class)
public class SkyRenderingMixin {
    @Inject(method = "renderSky", at = @At("HEAD"), cancellable = true)
    private void poison$sky(float red, float green, float blue, CallbackInfo ci) {
        if (!Sky.active()) return;
        Sky.render(MinecraftClient.getInstance().getBufferBuilders().getEntityVertexConsumers());
        ci.cancel();
    }

    @Inject(method = "renderGlowingSky", at = @At("HEAD"), cancellable = true)
    private void poison$glowing(MatrixStack m, VertexConsumerProvider.Immediate v, float a, int c, CallbackInfo ci) { if (Sky.active()) ci.cancel(); }

    @Inject(method = "renderCelestialBodies", at = @At("HEAD"), cancellable = true)
    private void poison$bodies(MatrixStack m, VertexConsumerProvider.Immediate v, float rot, int phase, float alpha, float stars, Fog fog, CallbackInfo ci) { if (Sky.active()) ci.cancel(); }

    @Inject(method = "renderSkyDark", at = @At("HEAD"), cancellable = true)
    private void poison$dark(MatrixStack m, CallbackInfo ci) { if (Sky.active()) ci.cancel(); }
}
