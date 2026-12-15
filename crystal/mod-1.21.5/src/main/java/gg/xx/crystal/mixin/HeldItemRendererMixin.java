package gg.xx.crystal.mixin;

import gg.xx.crystal.module.Modules;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hand Items: per-hand offset and size. */
@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void xx$start(AbstractClientPlayerEntity p, float tickDelta, float pitch, Hand hand, float swing, ItemStack item, float equip,
                          MatrixStack m, VertexConsumerProvider v, int light, CallbackInfo ci) {
        m.push();
        if (!Modules.HAND.on()) return;
        boolean main = hand == Hand.MAIN_HAND;
        Arm arm = main ? p.getMainArm() : p.getMainArm().getOpposite();
        float sign = arm == Arm.RIGHT ? 1 : -1;
        if (main) {
            m.translate(Modules.MAIN_X.f() * sign, Modules.MAIN_Y.f(), Modules.MAIN_Z.f());
            float s = Modules.MAIN_SCALE.f(); m.scale(s, s, s);
        } else {
            m.translate(Modules.OFF_X.f() * sign, Modules.OFF_Y.f(), Modules.OFF_Z.f());
            float s = Modules.OFF_SCALE.f(); m.scale(s, s, s);
        }
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void xx$end(AbstractClientPlayerEntity p, float tickDelta, float pitch, Hand hand, float swing, ItemStack item, float equip,
                        MatrixStack m, VertexConsumerProvider v, int light, CallbackInfo ci) {
        m.pop();
    }
}
