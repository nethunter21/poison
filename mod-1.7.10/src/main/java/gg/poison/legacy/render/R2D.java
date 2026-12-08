package gg.poison.legacy.render;

import org.lwjgl.opengl.GL11;

/**
 * Classic-layout drawing API, now backed by {@link Gfx} (anti-aliased shapes, gaussian glow)
 * and {@link TtfFont} (smooth Inter text with real soft text glow).
 */
public final class R2D {
    public static final float TEXT = 8f;

    public static void quad(double x1, double y1, double x2, double y2, int tl, int tr, int br, int bl) {
        Gfx.quad((float) x1, (float) y1, (float) x2, (float) y2, tl, tr, br, bl);
    }
    public static void rect(double x1, double y1, double x2, double y2, int c) { quad(x1, y1, x2, y2, c, c, c, c); }
    public static void hgrad(double x1, double y1, double x2, double y2, int l, int r) { quad(x1, y1, x2, y2, l, r, r, l); }
    public static void vgrad(double x1, double y1, double x2, double y2, int top, int bottom) { quad(x1, y1, x2, y2, top, top, bottom, bottom); }

    /** Soft neon glow around a rectangle. */
    public static void glow(double x1, double y1, double x2, double y2, int color, float strength) {
        if (strength <= 0) return;
        Gfx.glow((float) x1, (float) y1, (float) x2, (float) y2, 2, 7, Gfx.alpha(color, (int) (150 * Math.min(1.6f, strength))));
    }

    /** Text with a coloured bloom behind it. */
    public static void glowText(String s, float x, float y, int color, float strength) {
        if (strength > 0) TtfFont.BOLD.drawGlow(s, x, y, Gfx.alpha(color, (int) (190 * Math.min(1.3f, strength))), TEXT);
        TtfFont.BOLD.drawShadow(s, x, y, color, TEXT);
    }

    public static void text(String s, float x, float y, int color) { TtfFont.REGULAR.drawShadow(s, x, y, color, TEXT); }
    public static int width(String s) { return (int) Math.ceil(TtfFont.REGULAR.width(s, TEXT)); }

    /** Ring (or filled circle when inner == 0), gradient from inner to outer colour. */
    public static void ring(double cx, double cy, double inner, double outer, int cIn, int cOut) {
        Gl.begin();
        Gl.noTexture();
        GL11.glShadeModel(GL11.GL_SMOOTH);
        GL11.glBegin(GL11.GL_TRIANGLE_STRIP);
        int seg = Math.max(32, (int) (outer * 3));
        for (int i = 0; i <= seg; i++) {
            double a = i / (double) seg * Math.PI * 2;
            Gfx.color(cOut); GL11.glVertex2d(cx + Math.cos(a) * outer, cy + Math.sin(a) * outer);
            Gfx.color(cIn); GL11.glVertex2d(cx + Math.cos(a) * inner, cy + Math.sin(a) * inner);
        }
        GL11.glEnd();
        GL11.glShadeModel(GL11.GL_FLAT);
        Gl.end();
    }

    public static void line(double x1, double y1, double x2, double y2, float width, int color) {
        Gl.begin();
        Gl.noTexture();
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        GL11.glLineWidth(width);
        Gfx.color(color);
        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex2d(x1, y1);
        GL11.glVertex2d(x2, y2);
        GL11.glEnd();
        GL11.glLineWidth(1);
        GL11.glDisable(GL11.GL_LINE_SMOOTH);
        Gl.end();
    }

    private R2D() {}
}
