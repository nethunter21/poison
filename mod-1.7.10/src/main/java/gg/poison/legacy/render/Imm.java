package gg.poison.legacy.render;

import org.lwjgl.opengl.GL11;

/**
 * Immediate-mode stand-in for the 1.8 Tessellator/BufferBuilder API (1.7.10's Tessellator is different):
 * begin(mode) / vertex().texture().color().next() / draw(). Straight GL, no buffering.
 */
public final class Imm {
    public static final Imm INSTANCE = new Imm();
    public static final int POSITION_COLOR = 0, POSITION_TEXTURE = 1, POSITION = 2;
    private double x, y, z; private float u, v; private int r = 255, g = 255, b = 255, a = 255; private boolean tex, col;

    public static Imm getInstance() { return INSTANCE; }
    public Imm getBuffer() { return this; }
    public void begin(int mode, int fmt) { GL11.glBegin(mode); }
    public Imm vertex(double x, double y, double z) { this.x = x; this.y = y; this.z = z; return this; }
    public Imm texture(double u, double v) { this.u = (float) u; this.v = (float) v; tex = true; return this; }
    public Imm color(int r, int g, int b, int a) { this.r = r; this.g = g; this.b = b; this.a = a; col = true; return this; }
    public Imm color(float r, float g, float b, float a) { return color((int) (r * 255), (int) (g * 255), (int) (b * 255), (int) (a * 255)); }
    public void next() {
        if (col) GL11.glColor4ub((byte) r, (byte) g, (byte) b, (byte) a);
        if (tex) GL11.glTexCoord2f(u, v);
        GL11.glVertex3d(x, y, z);
        tex = col = false;
    }
    public void draw() { GL11.glEnd(); }
}
