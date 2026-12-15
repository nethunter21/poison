package gg.xx.crystal.mixin;

import gg.xx.crystal.module.Modules;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.Fog;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No distance fog on land (water/lava/blindness fog untouched). */
@Mixin(BackgroundRenderer.class)
public class BackgroundRendererMixin {
    @Inject(method = "applyFog", at = @At("RETURN"), cancellable = true)
    private static void xx$fog(Camera camera, BackgroundRenderer.FogType type, Vector4f color, float viewDistance, boolean thickFog, float tickDelta, CallbackInfoReturnable<Fog> cir) {
        if (!Modules.CLEAN_SCREEN.on() || !Modules.CLEAN_FOG.get() || type != BackgroundRenderer.FogType.FOG_TERRAIN) return;
        if (camera.getSubmersionType() != CameraSubmersionType.NONE) return;
        if (camera.getFocusedEntity() instanceof net.minecraft.entity.LivingEntity le
            && (le.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.BLINDNESS) || le.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.DARKNESS))) return;
        Fog f = cir.getReturnValue();
        cir.setReturnValue(new Fog(viewDistance * 4, viewDistance * 5, f.shape(), f.red(), f.green(), f.blue(), f.alpha()));
    }
}
