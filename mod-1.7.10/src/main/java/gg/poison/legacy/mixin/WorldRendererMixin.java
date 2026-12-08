package gg.poison.legacy.mixin;

import gg.poison.legacy.module.Modules;
import gg.poison.legacy.render.WorldFx;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public class WorldRendererMixin {
    /** Custom skybox (overworld only; vanilla sky until the texture is ready). */
    @Inject(method = "renderSky", at = @At("HEAD"), cancellable = true)
    private void poison$sky(float tickDelta, int anaglyph, CallbackInfo ci) {
        net.minecraft.client.MinecraftClient mc = net.minecraft.client.MinecraftClient.getInstance();
        if (mc.world == null || mc.world.dimension.dimensionType != 0 || !gg.poison.legacy.render.Sky.active()) return;
        gg.poison.legacy.render.Sky.render();
        ci.cancel();
    }

    /** Neon block outline on the block YOU are looking at (same block vanilla outlines). */
    @Inject(method = "drawBlockOutline", at = @At("HEAD"), cancellable = true)
    private void poison$outline(PlayerEntity player, BlockHitResult hit, int i, float tickDelta, CallbackInfo ci) {
        if (!Modules.BLOCK_OUTLINE.on() || i != 0) return;
        WorldFx.drawBlockOutline(hit, tickDelta);
        ci.cancel();
    }
}
