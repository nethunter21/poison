package gg.xx.crystal.render;

import com.mojang.blaze3d.systems.RenderSystem;
import gg.xx.crystal.module.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.GlUniform;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.util.Identifier;
import org.lwjgl.opengl.GL11;

/**
 * Frosted-glass backdrop for the HUD. Once per frame the world image is dual-Kawase blurred down to 1/8 and back up
 * to 1/4 resolution (5 passes on tiny buffers, a fraction of a millisecond). HUD panels then sample it with
 * screen-space UVs.
 */
public final class Blur {
    public static final Identifier TEX = Identifier.of("xxcrystal", "hud_blur");
    private static final SimpleFramebuffer[] down = new SimpleFramebuffer[3];
    private static SimpleFramebuffer up;
    private static boolean ready, registered;

    private static final AbstractTexture TEXTURE = new AbstractTexture() {
        @Override public int getGlId() { return up != null ? up.getColorAttachment() : 0; }
        @Override public void clearGlId() { }
        @Override public void close() { }
    };

    public static boolean ready() { return ready; }

    public static void capture() {
        ready = false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Modules.HUD_BLUR.get() || mc.world == null || mc.options.hudHidden) return;
        Framebuffer main = mc.getFramebuffer();
        int w = main.textureWidth, h = main.textureHeight;
        if (!registered) { mc.getTextureManager().registerTexture(TEX, TEXTURE); registered = true; }
        for (int i = 0; i < 3; i++) down[i] = Pass.fit(down[i], w >> (i + 1), h >> (i + 1), false);
        up = Pass.fit(up, w >> 2, h >> 2, false);

        Pass.filter(main.getColorAttachment(), GL11.GL_LINEAR);
        int src = main.getColorAttachment(), sw = w, sh = h;
        for (int i = 0; i < 3; i++) { pass(src, sw, sh, down[i], false); src = down[i].getColorAttachment(); sw = down[i].textureWidth; sh = down[i].textureHeight; }
        pass(src, sw, sh, up, true);
        Pass.filter(main.getColorAttachment(), GL11.GL_NEAREST);
        Pass.end(main);
        ready = true;
    }

    private static void pass(int src, int sw, int sh, SimpleFramebuffer dst, boolean isUp) {
        dst.beginWrite(true);
        ShaderProgram p = Pass.begin(Pass.KAWASE);
        if (p == null) return;
        RenderSystem.setShaderTexture(0, src);
        GlUniform hp = p.getUniform("HalfPixel");
        if (hp != null) hp.set(isUp ? 0.5f / sw * 1.5f : 0.5f / sw * 2f, isUp ? 0.5f / sh * 1.5f : 0.5f / sh * 2f);
        GlUniform u = p.getUniform("Up");
        if (u != null) u.set(isUp ? 1f : 0f);
        Pass.draw();
    }

    private Blur() {}
}
