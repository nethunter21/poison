package gg.poison.legacy.render;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

/**
 * 1.7.10 has no GL state cache, so this is a thin raw-GL stand-in with the same method names
 * the 1.8.9 sources use. Everything goes straight to OpenGL (always correct, never desynced).
 */
public final class GlStateManager {
    public static void pushMatrix() { GL11.glPushMatrix(); }
    public static void popMatrix() { GL11.glPopMatrix(); }
    public static void translate(double x, double y, double z) { GL11.glTranslated(x, y, z); }
    public static void translate(float x, float y, float z) { GL11.glTranslatef(x, y, z); }
    public static void rotate(float a, float x, float y, float z) { GL11.glRotatef(a, x, y, z); }
    public static void scale(double x, double y, double z) { GL11.glScaled(x, y, z); }
    public static void scale(float x, float y, float z) { GL11.glScalef(x, y, z); }
    public static void color(float r, float g, float b, float a) { GL11.glColor4f(r, g, b, a); }
    public static void color(float r, float g, float b) { GL11.glColor4f(r, g, b, 1); }
    public static void clearColor() { }
    public static void clearColor(float r, float g, float b, float a) { GL11.glClearColor(r, g, b, a); }
    public static void enableBlend() { GL11.glEnable(GL11.GL_BLEND); }
    public static void disableBlend() { GL11.glDisable(GL11.GL_BLEND); }
    public static void blendFunc(int s, int d) { GL11.glBlendFunc(s, d); }
    public static void blendFuncSeparate(int s, int d, int sa, int da) { GL14.glBlendFuncSeparate(s, d, sa, da); }
    public static void enableTexture() { GL11.glEnable(GL11.GL_TEXTURE_2D); }
    public static void disableTexture() { GL11.glDisable(GL11.GL_TEXTURE_2D); }
    public static void bindTexture(int t) { GL11.glBindTexture(GL11.GL_TEXTURE_2D, t); }
    public static void enableDepthTest() { GL11.glEnable(GL11.GL_DEPTH_TEST); }
    public static void disableDepthTest() { GL11.glDisable(GL11.GL_DEPTH_TEST); }
    public static void depthMask(boolean b) { GL11.glDepthMask(b); }
    public static void enableCull() { GL11.glEnable(GL11.GL_CULL_FACE); }
    public static void disableCull() { GL11.glDisable(GL11.GL_CULL_FACE); }
    public static void enableLighting() { GL11.glEnable(GL11.GL_LIGHTING); }
    public static void disableLighting() { GL11.glDisable(GL11.GL_LIGHTING); }
    public static void enableAlphaTest() { GL11.glEnable(GL11.GL_ALPHA_TEST); }
    public static void disableAlphaTest() { GL11.glDisable(GL11.GL_ALPHA_TEST); }
    public static void shadeModel(int m) { GL11.glShadeModel(m); }
    public static void enableFog() { GL11.glEnable(GL11.GL_FOG); }
    public static void disableFog() { GL11.glDisable(GL11.GL_FOG); }

    private GlStateManager() {}
}
