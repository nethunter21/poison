package gg.poison.legacy.cosmetics;

import gg.poison.legacy.render.Gl;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

/** Legacy GL backend: buffers quads (already in model space, pixels) and draws them in two passes. */
public final class LegacyPen extends Pen {
    public static final LegacyPen INSTANCE = new LegacyPen();
    private float[] solid = new float[4096 * 4], glowB = new float[4096 * 4];
    private int ns, ng;

    @Override
    protected void vertex(float x, float y, float z, int argb, boolean additive) {
        if (additive) {
            if (ng + 4 > glowB.length) glowB = java.util.Arrays.copyOf(glowB, glowB.length * 2);
            glowB[ng++] = x; glowB[ng++] = y; glowB[ng++] = z; glowB[ng++] = Float.intBitsToFloat(argb);
        } else {
            if (ns + 4 > solid.length) solid = java.util.Arrays.copyOf(solid, solid.length * 2);
            solid[ns++] = x; solid[ns++] = y; solid[ns++] = z; solid[ns++] = Float.intBitsToFloat(argb);
        }
    }

    private static void draw(float[] b, int n) {
        if (n == 0) return;
        GL11.glBegin(GL11.GL_QUADS);
        for (int i = 0; i < n; i += 4) {
            int c = Float.floatToRawIntBits(b[i + 3]);
            GL11.glColor4ub((byte) (c >> 16), (byte) (c >> 8), (byte) c, (byte) (c >>> 24));
            GL11.glVertex3f(b[i] * 0.0625f, b[i + 1] * 0.0625f, b[i + 2] * 0.0625f);
        }
        GL11.glEnd();
    }

    /** Draw everything buffered since reset(). The GL modelview must be the model space. */
    public void flush() {
        if (ns == 0 && ng == 0) return;
        GL13.glActiveTexture(GL13.GL_TEXTURE1);
        boolean lm = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        boolean light = GL11.glIsEnabled(GL11.GL_LIGHTING);
        Gl.begin();
        Gl.noTexture();
        GL11.glShadeModel(GL11.GL_SMOOTH);
        Gl.depth(true, true);
        draw(solid, ns);
        // emissive pass: full bright, additive, no depth write
        if (lm) { GL13.glActiveTexture(GL13.GL_TEXTURE1); GL11.glDisable(GL11.GL_TEXTURE_2D); GL13.glActiveTexture(GL13.GL_TEXTURE0); }
        Gl.additive(true);
        Gl.depth(true, false);
        draw(glowB, ng);
        if (lm) { GL13.glActiveTexture(GL13.GL_TEXTURE1); GL11.glEnable(GL11.GL_TEXTURE_2D); GL13.glActiveTexture(GL13.GL_TEXTURE0); }
        Gl.additive(false);
        Gl.depth(true, true);
        GL11.glShadeModel(GL11.GL_FLAT);
        Gl.end();
        if (light) GL11.glEnable(GL11.GL_LIGHTING);
        ns = ng = 0;
    }

    @Override
    public void reset() { super.reset(); ns = ng = 0; }
}
