package gg.poison.legacy.mixin;

import gg.poison.legacy.hud.Hud;
import gg.poison.legacy.module.Modules;
import gg.poison.legacy.render.MotionBlur;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InGameHud.class)
public class InGameHudMixin {
    /** Motion blur before any HUD element so the HUD stays sharp. */
    @Inject(method = "render", at = @At("HEAD"))
    private void poison$blur(float tickDelta, boolean screen, int mx, int my, CallbackInfo ci) { MotionBlur.apply(gg.poison.legacy.util.Compat.fps()); }

    @Inject(method = "render", at = @At("TAIL"))
    private void poison$hud(float tickDelta, boolean screen, int mx, int my, CallbackInfo ci) { Hud.render(); }

    /** Hearts / hunger / armor / air (1.7.10 draws them in one method). */
    @Inject(method = "method_5587", at = @At("HEAD"), cancellable = true)
    private void poison$status(int w, int h, CallbackInfo ci) { if (Modules.CUSTOM_HOTBAR.on()) ci.cancel(); }

    /** Vanilla hotbar slot items. */
    @Inject(method = "renderActionBar", at = @At("HEAD"), cancellable = true)
    private void poison$slot(int slot, int x, int y, float td, CallbackInfo ci) { if (Modules.CUSTOM_HOTBAR.on()) ci.cancel(); }

    /** 1.7.10 draws the hotbar, XP bar and crosshair inline: skip those exact sprites when POISON replaces them. */
    @org.spongepowered.asm.mixin.injection.Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/hud/InGameHud;drawTexture(IIIIII)V"))
    private void poison$sprite(InGameHud self, int x, int y, int u, int v, int w, int h) {
        boolean hotbar = Modules.CUSTOM_HOTBAR.on() && ((u == 0 && v == 0 && w == 182 && h == 22) || (u == 0 && v == 22 && w == 24 && h == 22));
        boolean xp = Modules.CUSTOM_HOTBAR.on() && Modules.HOTBAR_HIDE_XP.get() && u == 0 && (v == 64 || v == 69) && h == 5;
        boolean cross = Modules.CROSSHAIR.on() && u == 0 && v == 0 && w == 16 && h == 16;
        if (hotbar || xp || cross) return;
        self.drawTexture(x, y, u, v, w, h);
    }
}
