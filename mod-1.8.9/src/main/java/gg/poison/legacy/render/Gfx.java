package gg.poison.legacy.render;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL14;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;

/**
 * Clean 2D drawing for the legacy clients. Every shape is a handful of textured quads sampled
 * from small generated, mip-mapped textures: anti-aliased rounded rectangles and real gaussian
 * glow at any size, for a few vertices each (far cheaper than the old layered-rectangle glow).
 */
public final class Gfx {
    private static int discTex = -1, glowTex = -1;
    private static final Map<String, Integer> ICONS = new HashMap<>();

    // ------------------------------------------------------------------ textures
    /** Upload ARGB pixels as an RGBA texture (linear filtering, mip-mapped). */
    public static int upload(int[] argb, int w, int h, boolean mip) {
        ByteBuffer buf = BufferUtils.createByteBuffer(w * h * 4);
        for (int p : argb) buf.put((byte) (p >> 16)).put((byte) (p >> 8)).put((byte) p).put((byte) (p >>> 24));
        buf.flip();
        int id = Gl.newTexture();
        Gl.bind(id);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, mip ? GL11.GL_LINEAR_MIPMAP_LINEAR : GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, mip ? 6 : 0);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL14.GL_GENERATE_MIPMAP, mip ? GL11.GL_TRUE : GL11.GL_FALSE);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, w, h, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buf);
        return id;
    }

    /** White disc with a 1px anti-aliased rim: the source of every rounded corner. */
    public static int disc() {
        if (discTex < 0) {
            int s = 128;
            int[] px = new int[s * s];
            double r = s / 2.0;
            for (int y = 0; y < s; y++) for (int x = 0; x < s; x++) {
                double d = Math.hypot(x + 0.5 - r, y + 0.5 - r);
                double a = Math.max(0, Math.min(1, r - d));
                px[y * s + x] = ((int) Math.round(a * 255) << 24) | 0xFFFFFF;
            }
            discTex = upload(px, s, s, true);
        }
        return discTex;
    }

    /** Radial falloff (smooth, gaussian-like): the source of every glow. */
    public static int glowTexture() {
        if (glowTex < 0) {
            int s = 128;
            int[] px = new int[s * s];
            double r = s / 2.0;
            for (int y = 0; y < s; y++) for (int x = 0; x < s; x++) {
                double t = Math.min(1, Math.hypot(x + 0.5 - r, y + 0.5 - r) / r);
                double a = Math.exp(-t * t * 4.2) * (1 - t * t); // soft core, reaches exactly 0 at the rim
                px[y * s + x] = ((int) Math.round(Math.max(0, a) * 255) << 24) | 0xFFFFFF;
            }
            glowTex = upload(px, s, s, true);
        }
        return glowTex;
    }

    /** Icon from assets/poison/textures/gui/icons/&lt;name&gt;.png (white artwork, tinted when drawn). */
    public static int icon(String name) {
        Integer id = ICONS.get(name);
        if (id != null) return id;
        int tex = -1;
        try (InputStream in = Gfx.class.getResourceAsStream("/assets/poison/textures/gui/icons/" + name + ".png")) {
            if (in != null) {
                BufferedImage img = ImageIO.read(in);
                int w = img.getWidth(), h = img.getHeight();
                tex = upload(img.getRGB(0, 0, w, h, null, 0, w), w, h, true);
            }
        } catch (Exception ignored) { }
        ICONS.put(name, tex);
        return tex;
    }

    // ------------------------------------------------------------------ primitives
    public static void color(int argb) {
        GL11.glColor4f(((argb >> 16) & 255) / 255f, ((argb >> 8) & 255) / 255f, (argb & 255) / 255f, (argb >>> 24) / 255f);
    }
    public static int alpha(int c, int a) { return (Math.max(0, Math.min(255, a)) << 24) | (c & 0xFFFFFF); }
    public static int mulAlpha(int c, float f) { return alpha(c, (int) ((c >>> 24) * f)); }

    /** Plain rectangle with a colour per corner (tl, tr, br, bl). */
    public static void quad(float x1, float y1, float x2, float y2, int tl, int tr, int br, int bl) {
        Gl.begin();
        Gl.noTexture();
        GL11.glShadeModel(GL11.GL_SMOOTH);
        GL11.glBegin(GL11.GL_QUADS);
        color(tl); GL11.glVertex2f(x1, y1);
        color(bl); GL11.glVertex2f(x1, y2);
        color(br); GL11.glVertex2f(x2, y2);
        color(tr); GL11.glVertex2f(x2, y1);
        GL11.glEnd();
        GL11.glShadeModel(GL11.GL_FLAT);
        Gl.end();
    }
    public static void rect(float x1, float y1, float x2, float y2, int c) { quad(x1, y1, x2, y2, c, c, c, c); }
    public static void hgrad(float x1, float y1, float x2, float y2, int l, int r) { quad(x1, y1, x2, y2, l, r, r, l); }
    public static void vgrad(float x1, float y1, float x2, float y2, int t, int b) { quad(x1, y1, x2, y2, t, t, b, b); }

    /**
     * Nine-slice draw of a radial texture: corners use the texture quadrants, edges stretch its
     * middle row/column, the centre samples the middle texel. ox/oy = outer rect, b = border size.
     */
    private static void nine(int tex, float x1, float y1, float x2, float y2, float b, int col) {
        if (x2 - x1 < 2 * b) { float m = (x1 + x2) / 2; x1 = m - b; x2 = m + b; }
        if (y2 - y1 < 2 * b) { float m = (y1 + y2) / 2; y1 = m - b; y2 = m + b; }
        float[] xs = { x1, x1 + b, x2 - b, x2 }, ys = { y1, y1 + b, y2 - b, y2 };
        float[] us = { 0, 0.5f, 0.5f, 1 };
        Gl.begin();
        Gl.bind(tex);
        color(col);
        GL11.glBegin(GL11.GL_QUADS);
        for (int j = 0; j < 3; j++) for (int i = 0; i < 3; i++) {
            GL11.glTexCoord2f(us[i], us[j]); GL11.glVertex2f(xs[i], ys[j]);
            GL11.glTexCoord2f(us[i], us[j + 1]); GL11.glVertex2f(xs[i], ys[j + 1]);
            GL11.glTexCoord2f(us[i + 1], us[j + 1]); GL11.glVertex2f(xs[i + 1], ys[j + 1]);
            GL11.glTexCoord2f(us[i + 1], us[j]); GL11.glVertex2f(xs[i + 1], ys[j]);
        }
        GL11.glEnd();
        Gl.end();
    }

    /** Anti-aliased rounded rectangle. */
    public static void round(float x1, float y1, float x2, float y2, float r, int col) {
        if ((col >>> 24) == 0) return;
        r = Math.max(0.01f, Math.min(r, Math.min(x2 - x1, y2 - y1) / 2f));
        nine(disc(), x1, y1, x2, y2, r, col);
    }
    public static void pill(float x1, float y1, float x2, float y2, int col) { round(x1, y1, x2, y2, (y2 - y1) / 2f, col); }
    public static void circle(float cx, float cy, float r, int col) { round(cx - r, cy - r, cx + r, cy + r, r, col); }

    /** Soft glow around a (rounded) rectangle, `size` GUI units wide. */
    public static void glow(float x1, float y1, float x2, float y2, float r, float size, int col) {
        if ((col >>> 24) == 0 || size <= 0) return;
        float inset = Math.min(r, Math.min(x2 - x1, y2 - y1) / 2f);
        float b = size + inset;
        nine(glowTexture(), x1 + inset - b, y1 + inset - b, x2 - inset + b, y2 - inset + b, b, col);
    }
    /** Glow dot / light blob. */
    public static void blob(float cx, float cy, float r, int col) { nine(glowTexture(), cx - r, cy - r, cx + r, cy + r, r, col); }

    /** Ring outline (anti-aliased): outer disc minus inner via two pills is not possible, so a strip. */
    public static void ring(float cx, float cy, float r, float w, int col) {
        Gl.begin();
        Gl.noTexture();
        color(col);
        GL11.glBegin(GL11.GL_TRIANGLE_STRIP);
        int seg = Math.max(24, (int) (r * 4));
        for (int i = 0; i <= seg; i++) {
            double a = i * Math.PI * 2 / seg;
            float c = (float) Math.cos(a), s = (float) Math.sin(a);
            GL11.glVertex2f(cx + c * (r + w / 2), cy + s * (r + w / 2));
            GL11.glVertex2f(cx + c * (r - w / 2), cy + s * (r - w / 2));
        }
        GL11.glEnd();
        Gl.end();
    }

    /** Draws a tinted icon. */
    public static void icon(String name, float x, float y, float size, int col) { image(icon(name), x, y, size, size, col); }

    public static void image(int tex, float x, float y, float w, float h, int col) {
        if (tex < 0) return;
        Gl.begin();
        Gl.bind(tex);
        color(col);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0, 0); GL11.glVertex2f(x, y);
        GL11.glTexCoord2f(0, 1); GL11.glVertex2f(x, y + h);
        GL11.glTexCoord2f(1, 1); GL11.glVertex2f(x + w, y + h);
        GL11.glTexCoord2f(1, 0); GL11.glVertex2f(x + w, y);
        GL11.glEnd();
        Gl.end();
    }

    private Gfx() {}
}
