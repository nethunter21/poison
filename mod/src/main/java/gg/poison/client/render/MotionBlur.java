package gg.poison.client.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import gg.poison.client.module.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import org.lwjgl.opengl.GL11;

/**
 * Motion blur (Lunar/Badlion style, cleaner). Before the HUD each frame:
 *   accum = mix(frame, accum, keep)  inside a 16-bit accumulation buffer
 *   screen = accum
 * 16-bit accumulation lets trails fade out fully with no banding or stuck "ghost" pixels, and
 * `keep` is converted per frame so a trail lasts the same time at 60 or 400 fps. HUD stays sharp.
 */
public final class MotionBlur {
    private static SimpleFramebuffer accum;
    private static boolean primed;
    private static Object lastWorld;

    private static void hiPrecision(SimpleFramebuffer fb, int w, int h) {
        GlStateManager._bindTexture(fb.getColorAttachment());
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA16, w, h, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (java.nio.ByteBuffer) null);
        GlStateManager._bindTexture(0);
    }

    public static float keep(int fps) {
        float s = Modules.MB_STRENGTH.f();
        if (!Modules.MB_FPS_SCALE.get()) return s;
        return (float) Math.pow(s, 60.0 / Math.max(15, Math.min(1000, fps)));
    }

    private static void quad(int tex, float sw, float sh, float a) {
        RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);
        RenderSystem.setShaderTexture(0, tex);
        int c = (Math.max(0, Math.min(255, Math.round(a * 255))) << 24) | 0xFFFFFF;
        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        // framebuffer textures are bottom-up
        b.vertex(0, sh, 0).texture(0, 0).color(c);
        b.vertex(sw, sh, 0).texture(1, 0).color(c);
        b.vertex(sw, 0, 0).texture(1, 1).color(c);
        b.vertex(0, 0, 0).texture(0, 1).color(c);
        BufferRenderer.drawWithGlobalProgram(b.end());
    }

    public static void apply(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Modules.MOTION_BLUR.on() || mc.world == null) { primed = false; return; }
        if (mc.world != lastWorld) { lastWorld = mc.world; primed = false; }
        Framebuffer main = mc.getFramebuffer();
        int w = main.textureWidth, h = main.textureHeight;
        if (accum == null) {
            accum = new SimpleFramebuffer(w, h, false);
            hiPrecision(accum, w, h);
            primed = false;
        } else if (accum.textureWidth != w || accum.textureHeight != h) {
            accum.resize(w, h);
            hiPrecision(accum, w, h);
            primed = false;
        }
        ctx.draw();
        float sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);

        // 1) fold this frame into the accumulator
        accum.beginWrite(true);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        quad(main.getColorAttachment(), sw, sh, primed ? 1f - keep(mc.getCurrentFps()) : 1f);

        // 2) present
        main.beginWrite(true);
        RenderSystem.disableBlend();
        quad(accum.getColorAttachment(), sw, sh, 1f);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        primed = true;
    }

    public static void reset() { primed = false; }

    private MotionBlur() {}
}
