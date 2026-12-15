package gg.xx.crystal.mixin;

import gg.xx.crystal.module.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Unique private Object xx$tilt;

    /** Totem pop animation size (0 hides it). */
    @Inject(method = "renderFloatingItem", at = @At("HEAD"), cancellable = true)
    private void xx$totemStart(DrawContext ctx, float delta, CallbackInfo ci) {
        if (!Modules.TOTEM_POP.on()) return;
        float s = Modules.TOTEM_SCALE.f();
        if (s <= 0.001f) { ci.cancel(); return; }
        float cx = ctx.getScaledWindowWidth() / 2f, cy = ctx.getScaledWindowHeight() / 2f;
        ctx.getMatrices().push();
        ctx.getMatrices().translate(cx, cy, 0);
        ctx.getMatrices().scale(s, s, 1);
        ctx.getMatrices().translate(-cx, -cy, 0);
    }

    @Inject(method = "renderFloatingItem", at = @At("RETURN"))
    private void xx$totemEnd(DrawContext ctx, float delta, CallbackInfo ci) {
        if (Modules.TOTEM_POP.on() && Modules.TOTEM_SCALE.f() > 0.001f) ctx.getMatrices().pop();
    }

    /** Hurt cam strength: swaps vanilla's damage-tilt value only while the tilt is applied (never saved). */
    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void xx$hurtStart(MatrixStack m, float d, CallbackInfo ci) {
        if (!Modules.HURT_CAM.on()) return;
        float a = Modules.HURT_CAM_AMOUNT.f() / 100f;
        if (a <= 0) { ci.cancel(); return; }
        var opt = (SimpleOptionAccessor) (Object) MinecraftClient.getInstance().options.getDamageTiltStrength();
        xx$tilt = opt.xx$get();
        opt.xx$set((double) a * (Double) xx$tilt);
    }

    @Inject(method = "tiltViewWhenHurt", at = @At("RETURN"))
    private void xx$hurtEnd(MatrixStack m, float d, CallbackInfo ci) {
        if (xx$tilt == null) return;
        ((SimpleOptionAccessor) (Object) MinecraftClient.getInstance().options.getDamageTiltStrength()).xx$set(xx$tilt);
        xx$tilt = null;
    }
}
