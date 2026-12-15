package gg.xx.crystal.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gl.Defines;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.ShaderProgramKey;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import org.lwjgl.opengl.GL11;

/** Full-screen shader passes for the post effects. */
public final class Pass {
    public static final ShaderProgramKey MBLUR = key("mblur"), KAWASE = key("kawase");
    private static ShaderProgramKey key(String n) { return new ShaderProgramKey(Identifier.of("xxcrystal", "core/" + n), VertexFormats.POSITION, Defines.EMPTY); }

    public static ShaderProgram begin(ShaderProgramKey k) {
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        return RenderSystem.setShader(k);
    }

    public static void draw() {
        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION);
        b.vertex(-1, -1, 0); b.vertex(1, -1, 0); b.vertex(1, 1, 0); b.vertex(-1, 1, 0);
        BufferRenderer.drawWithGlobalProgram(b.end());
    }

    public static void end(Framebuffer main) {
        main.beginWrite(true);
        RenderSystem.setShaderTexture(0, 0);
        RenderSystem.setShaderTexture(1, 0);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    /** (Re)create a linear-filtered colour buffer of the given size. */
    public static SimpleFramebuffer fit(SimpleFramebuffer fb, int w, int h, boolean depth) {
        w = Math.max(1, w); h = Math.max(1, h);
        if (fb == null) { fb = new SimpleFramebuffer(w, h, depth); fb.setTexFilter(GL11.GL_LINEAR); }
        else if (fb.textureWidth != w || fb.textureHeight != h) { fb.resize(w, h); fb.setTexFilter(GL11.GL_LINEAR); }
        return fb;
    }

    public static void filter(int tex, int f) {
        GlStateManager._bindTexture(tex);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, f);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, f);
        GlStateManager._bindTexture(0);
    }

    private Pass() {}
}
