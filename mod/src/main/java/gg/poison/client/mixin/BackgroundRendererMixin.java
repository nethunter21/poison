package gg.poison.client.mixin;

import gg.poison.client.render.Sky;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.world.ClientWorld;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Blends fog / clear colour toward the custom sky's horizon so terrain melts into it. */
@Mixin(BackgroundRenderer.class)
public class BackgroundRendererMixin {
    @Inject(method = "getFogColor", at = @At("RETURN"))
    private static void poison$fog(Camera camera, float tickDelta, ClientWorld world, int dist, float dark, CallbackInfoReturnable<Vector4f> cir) {
        if (camera.getSubmersionType() != CameraSubmersionType.NONE || !Sky.active()) return;
        int h = Sky.horizon();
        Vector4f v = cir.getReturnValue();
        float k = 0.7f;
        v.x += (((h >> 16) & 255) / 255f - v.x) * k;
        v.y += (((h >> 8) & 255) / 255f - v.y) * k;
        v.z += ((h & 255) / 255f - v.z) * k;
    }
}
