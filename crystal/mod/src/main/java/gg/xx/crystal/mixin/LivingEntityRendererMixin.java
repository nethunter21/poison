package gg.xx.crystal.mixin;

import gg.xx.crystal.module.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 3rd Person Nametag: vanilla never labels the camera entity; we do in third person. */
@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {
    @Inject(method = "hasLabel(Lnet/minecraft/entity/LivingEntity;D)Z", at = @At("RETURN"), cancellable = true)
    private void xx$selfTag(LivingEntity e, double d, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() || !Modules.SELF_NAMETAG.on()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (e == mc.player && e == mc.getCameraEntity() && !mc.options.getPerspective().isFirstPerson()
                && MinecraftClient.isHudEnabled() && !e.isInvisibleTo(mc.player)) cir.setReturnValue(true);
    }
}
