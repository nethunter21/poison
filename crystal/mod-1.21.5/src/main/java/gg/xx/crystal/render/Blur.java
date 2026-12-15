package gg.xx.crystal.render;

import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import gg.xx.crystal.module.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.util.Identifier;

/**
 * Frosted-glass backdrop for the HUD. Once per frame the world image is dual-Kawase blurred down to 1/8 and back up
 * to 1/4 resolution (5 passes on tiny buffers). HUD panels then sample it with screen-space UVs.
 */
public final class Blur {
    public static final Identifier TEX = Identifier.of("xxcrystal", "hud_blur");
    private static final SimpleFramebuffer[] down = new SimpleFramebuffer[3];
    private static SimpleFramebuffer up;
    private static boolean ready, registered;

    private static final AbstractTexture TEXTURE = new AbstractTexture() {
        @Override public GpuTexture getGlTexture() { return up != null ? up.getColorAttachment() : null; }
        @Override public void close() { }
    };

    public static boolean ready() { return ready; }

    public static void capture() {
        ready = false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Modules.HUD_BLUR.get() || mc.world == null || mc.options.hudHidden) return;
        Framebuffer main = mc.getFramebuffer();
        int w = main.textureWidth, h = main.textureHeight;
        GpuTexture src = main.getColorAttachment();
        if (src == null) return;
        if (!registered) { mc.getTextureManager().registerTexture(TEX, TEXTURE); registered = true; }
        for (int i = 0; i < 3; i++) down[i] = Pass.fit(down[i], "blur" + i, w >> (i + 1), h >> (i + 1), false);
        up = Pass.fit(up, "blurup", w >> 2, h >> 2, false);
        src.setTextureFilter(FilterMode.LINEAR, false);
        int sw = w, sh = h;
        for (int i = 0; i < 3; i++) { pass(src, sw, sh, down[i], false); src = down[i].getColorAttachment(); sw = down[i].textureWidth; sh = down[i].textureHeight; }
        pass(src, sw, sh, up, true);
        main.getColorAttachment().setTextureFilter(FilterMode.NEAREST, false);
        ready = true;
    }

    private static void pass(GpuTexture src, int sw, int sh, SimpleFramebuffer dst, boolean isUp) {
        float k = isUp ? 0.75f : 1f;
        Pass.run(dst.getColorAttachment(), Pass.KAWASE, p -> {
            p.bindSampler("Sampler0", src);
            p.setUniform("HalfPixel", k / sw, k / sh);
            p.setUniform("Up", isUp ? 1f : 0f);
        });
    }

    private Blur() {}
}
