package gg.poison.legacy.mixin;

import gg.poison.legacy.PoisonLegacy;
import gg.poison.legacy.module.Modules;
import gg.poison.legacy.render.WorldFx;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @org.spongepowered.asm.mixin.Shadow private float fogRed;
    @org.spongepowered.asm.mixin.Shadow private float fogGreen;
    @org.spongepowered.asm.mixin.Shadow private float fogBlue;

    /** Blend the fog / clear colour into the custom sky's horizon so the world fades into it. */
    @Inject(method = "updateFog", at = @At("TAIL"))
    private void poison$skyFog(float tickDelta, CallbackInfo ci) {
        net.minecraft.client.MinecraftClient mc = net.minecraft.client.MinecraftClient.getInstance();
        if (mc.world == null || mc.world.dimension.getType() != 0 || !gg.poison.legacy.module.Modules.SKYBOX.on()) return;
        if (mc.getCameraEntity() != null && mc.getCameraEntity().isSubmergedIn(net.minecraft.block.material.Material.WATER)) return;
        int h = gg.poison.legacy.render.Sky.horizon();
        float k = 0.7f;
        fogRed += (((h >> 16) & 255) / 255f - fogRed) * k;
        fogGreen += (((h >> 8) & 255) / 255f - fogGreen) * k;
        fogBlue += ((h & 255) / 255f - fogBlue) * k;
        com.mojang.blaze3d.platform.GlStateManager.clearColor(fogRed, fogGreen, fogBlue, 0f);
    }

    /** Smooth sneak: camera eye height only. */
    @org.spongepowered.asm.mixin.injection.Redirect(method = "transformCamera", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;getEyeHeight()F"))
    private float poison$smoothSneak(net.minecraft.entity.Entity e) {
        float h = e.getEyeHeight();
        return e == net.minecraft.client.MinecraftClient.getInstance().player ? gg.poison.legacy.render.Sneak.eye(h) : h;
    }

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void poison$zoom(float tickDelta, boolean changingFov, CallbackInfoReturnable<Float> cir) {
        float z = PoisonLegacy.zoomFactor();
        if (z != 1f) cir.setReturnValue(cir.getReturnValue() / z);
    }

    @Inject(method = "bobViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void poison$noHurtCam(float tickDelta, CallbackInfo ci) { if (Modules.NO_HURT_CAM.on()) ci.cancel(); }

    /** World-space effects, drawn with the camera transform right before the hand. */
    @Inject(method = "renderWorld(IFJ)V", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V", args = "ldc=hand"))
    private void poison$worldFx(int anaglyph, float tickDelta, long limitTime, CallbackInfo ci) { WorldFx.render(tickDelta); }
}
