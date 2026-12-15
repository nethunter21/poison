package gg.xx.crystal.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import gg.xx.crystal.module.Modules;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.GlUniform;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * Motion blur, two modes.
 *  smooth: real per-pixel camera motion blur. Each pixel is reprojected through the depth buffer to where it was one
 *          60 Hz frame ago and blurred along that path. Runs before the hand and HUD, so both stay sharp. Same look at
 *          any frame rate, no ghosting, no smearing when you stand still.
 *  trails: the classic Lunar/Badlion frame-accumulation look.
 */
public final class MotionBlur {
    // ---------------------------------------------------------------- smooth (per-pixel)
    private static SimpleFramebuffer copy;
    private static final int HIST = 64;
    private static final long[] hTime = new long[HIST];
    private static final Matrix4f[] hMat = new Matrix4f[HIST];
    private static final Vec3d[] hCam = new Vec3d[HIST];
    private static int hHead, hCount;
    private static Object hWorld;

    public static boolean smooth() { return Modules.MB_MODE.is("smooth"); }

    /** Called at the end of world rendering (before hand / HUD). */
    public static void world(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Modules.MOTION_BLUR.on() || !smooth() || mc.world == null) { hCount = 0; return; }
        if (mc.world != hWorld) { hWorld = mc.world; hCount = 0; }
        long now = System.nanoTime();
        Matrix4f vp = new Matrix4f(ctx.projectionMatrix()).mul(ctx.positionMatrix());
        Vec3d cam = ctx.camera().getPos();

        // the camera as it was ~1/60 s ago (fps independent shutter)
        long target = 16_666_667L;
        int best = -1; long bestAge = 0;
        for (int i = 0; i < hCount; i++) {
            int k = Math.floorMod(hHead - 1 - i, HIST);
            long age = now - hTime[k];
            if (age <= 0) continue;
            best = k; bestAge = age;
            if (age >= target) break;
        }
        hHead = (hHead + 1) % HIST;
        int slot = Math.floorMod(hHead - 1, HIST);
        hTime[slot] = now; hMat[slot] = vp; hCam[slot] = cam;
        hCount = Math.min(HIST, hCount + 1);
        if (best < 0 || bestAge > 250_000_000L) return;
        if (cam.squaredDistanceTo(hCam[best]) > 100) return; // teleported

        Vec3d d = cam.subtract(hCam[best]);
        Matrix4f reproj = new Matrix4f(hMat[best]).translate((float) d.x, (float) d.y, (float) d.z).mul(new Matrix4f(vp).invert());
        float strength = Modules.MB_STRENGTH.f() * 2.2f * (float) (target / (double) Math.max(bestAge, 1_000_000L));

        Framebuffer main = mc.getFramebuffer();
        int w = main.textureWidth, h = main.textureHeight;
        if (copy == null) { copy = new SimpleFramebuffer(w, h, true); }
        else if (copy.textureWidth != w || copy.textureHeight != h) copy.resize(w, h);
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.fbo);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, copy.fbo);
        GlStateManager._glBlitFrameBuffer(0, 0, w, h, 0, 0, w, h, GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, GL11.GL_NEAREST);

        main.beginWrite(true);
        ShaderProgram p = Pass.begin(Pass.MBLUR);
        if (p != null) {
            RenderSystem.setShaderTexture(0, copy.getColorAttachment());
            RenderSystem.setShaderTexture(1, copy.getDepthAttachment());
            GlUniform u = p.getUniform("Reproj"); if (u != null) u.set(reproj);
            u = p.getUniform("Strength"); if (u != null) u.set(strength);
            u = p.getUniform("TexelSize"); if (u != null) u.set(1f / w, 1f / h);
            Pass.draw();
        }
        Pass.end(main);
    }

    // ---------------------------------------------------------------- trails (classic accumulation)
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
        return (float) Math.pow(s, 60.0 / Math.max(15, Math.min(1000, fps)));
    }

    private static void quad(int tex, float sw, float sh, float a) {
        RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);
        RenderSystem.setShaderTexture(0, tex);
        int c = (Math.max(0, Math.min(255, Math.round(a * 255))) << 24) | 0xFFFFFF;
        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        b.vertex(0, sh, 0).texture(0, 0).color(c);
        b.vertex(sw, sh, 0).texture(1, 0).color(c);
        b.vertex(sw, 0, 0).texture(1, 1).color(c);
        b.vertex(0, 0, 0).texture(0, 1).color(c);
        BufferRenderer.drawWithGlobalProgram(b.end());
    }

    public static void apply(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Modules.MOTION_BLUR.on() || smooth() || mc.world == null) { primed = false; return; }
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
        accum.beginWrite(true);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        quad(main.getColorAttachment(), sw, sh, primed ? 1f - keep(mc.getCurrentFps()) : 1f);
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

    public static void reset() { primed = false; hCount = 0; }

    private MotionBlur() {}
}
