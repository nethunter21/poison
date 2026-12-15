package gg.xx.crystal.mixin;

import gg.xx.crystal.module.Modules;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EndCrystalEntityRenderer;
import net.minecraft.client.render.entity.state.EndCrystalEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.decoration.EndCrystalEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Crystal Tweaks: size, spin speed, bounce, base. */
@Mixin(EndCrystalEntityRenderer.class)
public class EndCrystalEntityRendererMixin {
    @Inject(method = "updateRenderState(Lnet/minecraft/entity/decoration/EndCrystalEntity;Lnet/minecraft/client/render/entity/state/EndCrystalEntityRenderState;F)V", at = @At("TAIL"))
    private void xx$state(EndCrystalEntity e, EndCrystalEntityRenderState s, float d, CallbackInfo ci) {
        if (!Modules.CRYSTAL_LOOK.on()) return;
        s.age *= Modules.CRYSTAL_SPIN.f();
        if (!Modules.CRYSTAL_BASE.get()) s.baseVisible = false;
    }

    @Inject(method = "render(Lnet/minecraft/client/render/entity/state/EndCrystalEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V", at = @At("HEAD"))
    private void xx$scaleStart(EndCrystalEntityRenderState s, MatrixStack m, VertexConsumerProvider v, int light, CallbackInfo ci) {
        m.push();
        if (Modules.CRYSTAL_LOOK.on()) { float k = Modules.CRYSTAL_SCALE.f(); m.scale(k, k, k); }
    }

    @Inject(method = "render(Lnet/minecraft/client/render/entity/state/EndCrystalEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V", at = @At("RETURN"))
    private void xx$scaleEnd(EndCrystalEntityRenderState s, MatrixStack m, VertexConsumerProvider v, int light, CallbackInfo ci) {
        m.pop();
    }

    @Inject(method = "getYOffset", at = @At("HEAD"), cancellable = true)
    private static void xx$bounce(float age, CallbackInfoReturnable<Float> cir) {
        if (Modules.CRYSTAL_LOOK.on() && !Modules.CRYSTAL_BOUNCE.get()) cir.setReturnValue(-1.1f);
    }
}
