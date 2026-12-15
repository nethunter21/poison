package gg.xx.crystal.mixin;

import gg.xx.crystal.hud.Crosshair;
import gg.xx.crystal.hud.Hud;
import gg.xx.crystal.module.Modules;
import gg.xx.crystal.render.MotionBlur;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameHudMixin {
    /** Motion blur is composited after the world and before any HUD, so the HUD stays sharp. */
    @Inject(method = "render", at = @At("HEAD"))
    private void xx$blur(DrawContext ctx, RenderTickCounter t, CallbackInfo ci) { MotionBlur.apply(ctx); gg.xx.crystal.render.Blur.capture(); }

    @Inject(method = "render", at = @At("TAIL"))
    private void xx$hud(DrawContext ctx, RenderTickCounter t, CallbackInfo ci) { Hud.render(ctx); }

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void xx$crosshair(DrawContext ctx, RenderTickCounter t, CallbackInfo ci) {
        if (!Modules.CROSSHAIR.on()) return;
        ci.cancel();
        Crosshair.draw(ctx);
    }

    /** Our Potion Timers replace the vanilla effect icons. */
    @Inject(method = "renderStatusEffectOverlay", at = @At("HEAD"), cancellable = true)
    private void xx$effects(DrawContext ctx, RenderTickCounter t, CallbackInfo ci) {
        if (Modules.H_EFFECTS.on()) ci.cancel();
    }

    @Inject(method = "renderVignetteOverlay", at = @At("HEAD"), cancellable = true)
    private void xx$vignette(DrawContext ctx, Entity e, CallbackInfo ci) {
        if (Modules.CLEAN_SCREEN.on() && Modules.CLEAN_VIGNETTE.get()) ci.cancel();
    }

    @Inject(method = "renderOverlay", at = @At("HEAD"), cancellable = true)
    private void xx$pumpkin(DrawContext ctx, Identifier tex, float opacity, CallbackInfo ci) {
        if (Modules.CLEAN_SCREEN.on() && Modules.CLEAN_PUMPKIN.get() && tex.getPath().contains("pumpkinblur")) ci.cancel();
    }

    @Inject(method = "renderNauseaOverlay", at = @At("HEAD"), cancellable = true)
    private void xx$nausea(DrawContext ctx, float d, CallbackInfo ci) {
        if (Modules.CLEAN_SCREEN.on() && Modules.CLEAN_DISTORT.get()) ci.cancel();
    }

    @Inject(method = "renderPortalOverlay", at = @At("HEAD"), cancellable = true)
    private void xx$portal(DrawContext ctx, float d, CallbackInfo ci) {
        if (Modules.CLEAN_SCREEN.on() && Modules.CLEAN_DISTORT.get()) ci.cancel();
    }
}
