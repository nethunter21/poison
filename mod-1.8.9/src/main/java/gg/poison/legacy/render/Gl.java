package gg.poison.legacy.render;

import com.mojang.blaze3d.platform.GlStateManager;
import org.lwjgl.opengl.GL11;

/**
 * The only place that talks to the game's GL state cache. Everything else (Gfx, TtfFont, WorldFx)
 * is version independent and goes through here, so the 1.7.10 build only swaps this file.
 */
public final class Gl {
    /** Blend on, alpha test off (it would clip soft edges), straight alpha blending. */
    public static void begin() {
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableAlphaTest();
        GlStateManager.disableCull();
        GlStateManager.disableLighting();
    }

    public static void end() {
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.enableAlphaTest();
        GlStateManager.enableCull();
        GlStateManager.enableTexture();
        GlStateManager.clearColor(); // forget the cached colour: we changed it with glColor
        GlStateManager.color(1, 1, 1, 1);
    }

    public static void additive(boolean on) {
        if (on) GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        else GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
    }

    public static void bind(int tex) { GlStateManager.enableTexture(); GlStateManager.bindTexture(tex); }
    public static void noTexture() { GlStateManager.disableTexture(); }
    public static int newTexture() { return GL11.glGenTextures(); }
    public static void depth(boolean test, boolean write) {
        if (test) GlStateManager.enableDepthTest(); else GlStateManager.disableDepthTest();
        GlStateManager.depthMask(write);
    }
    public static void fog(boolean on) { if (on) GlStateManager.enableFog(); else GlStateManager.disableFog(); }

    public static void lighting(boolean on) { if (on) GlStateManager.enableLighting(); else GlStateManager.disableLighting(); }

    public static void noBlend() { GlStateManager.disableBlend(); }
    public static void color(float r, float g, float b, float a) { GlStateManager.color(r, g, b, a); }

    public static void push() { GlStateManager.pushMatrix(); }
    public static void pop() { GlStateManager.popMatrix(); }
    public static void translate(double x, double y, double z) { GlStateManager.translate(x, y, z); }
    public static void scale(double x, double y, double z) { GlStateManager.scale(x, y, z); }
    public static void rotate(float deg, float x, float y, float z) { GlStateManager.rotate(deg, x, y, z); }

    private Gl() {}
}
