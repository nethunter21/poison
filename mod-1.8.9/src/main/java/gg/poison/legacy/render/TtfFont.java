package gg.poison.legacy.render;

import org.lwjgl.opengl.GL11;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.InputStream;

/**
 * Smooth TrueType text for the legacy clients (1.7.10 / 1.8.9 have no TTF support).
 * Glyphs are rasterised with Java2D into 256-codepoint atlas pages on first use (Inter, with a
 * system-font fallback for scripts Inter lacks, e.g. CJK), mip-mapped, and drawn as quads.
 * Each page also has a lazily built blurred copy, used for real soft text glow.
 */
public final class TtfFont {
    public static final TtfFont REGULAR = new TtfFont("/assets/poison/font/inter-semibold.ttf", 32);
    public static final TtfFont BOLD = new TtfFont("/assets/poison/font/inter-bold.ttf", 32);
    public static final TtfFont BIG = new TtfFont("/assets/poison/font/inter-bold.ttf", 72);

    private static final int PAD = 6;
    private final String resource;
    private final int raster;
    private Font font, fallback;
    private int lineH, ascent;
    private final Page[] pages = new Page[0x1100];

    private static final class Page {
        int tex = -1, glowTex = -1, w, h;
        int[] pixels;
        final float[] u0 = new float[256], v0 = new float[256], u1 = new float[256], v1 = new float[256];
        final float[] adv = new float[256], gw = new float[256];
    }

    private TtfFont(String resource, int raster) { this.resource = resource; this.raster = raster; }

    private void init() {
        if (font != null) return;
        try (InputStream in = TtfFont.class.getResourceAsStream(resource)) {
            font = Font.createFont(Font.TRUETYPE_FONT, in).deriveFont((float) raster);
        } catch (Exception e) {
            font = new Font("SansSerif", Font.BOLD, raster);
        }
        fallback = new Font("Dialog", Font.BOLD, raster);
        FontMetrics fm = metrics(font);
        ascent = fm.getAscent();
        lineH = fm.getAscent() + fm.getDescent();
    }

    private static FontMetrics metrics(Font f) {
        Graphics2D g = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
        g.setFont(f);
        FontMetrics fm = g.getFontMetrics();
        g.dispose();
        return fm;
    }

    private Page page(int cp) {
        int idx = cp >> 8;
        if (idx >= pages.length) idx = 0;
        Page p = pages[idx];
        if (p != null) return p;
        init();
        p = new Page();
        int base = idx << 8;
        // measure
        FontMetrics fm = metrics(font), fb = metrics(fallback);
        int cellH = lineH + PAD * 2, texW = 1024, x = 0, y = 0;
        int[] cx = new int[256], cy = new int[256], cw = new int[256];
        for (int i = 0; i < 256; i++) {
            int c = base + i;
            boolean own = font.canDisplay(c);
            FontMetrics m = own ? fm : fb;
            int w = Character.isValidCodePoint(c) && !Character.isISOControl(c) ? m.charWidth(c) : 0;
            p.adv[i] = w;
            int cell = w + PAD * 2 + 2;
            if (x + cell > texW) { x = 0; y += cellH; }
            cx[i] = x; cy[i] = y; cw[i] = cell;
            x += cell;
        }
        int texH = 64;
        while (texH < y + cellH) texH <<= 1;
        BufferedImage img = new BufferedImage(texW, texH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setColor(Color.WHITE);
        for (int i = 0; i < 256; i++) {
            int c = base + i;
            if (p.adv[i] <= 0) continue;
            g.setFont(font.canDisplay(c) ? font : fallback);
            g.drawString(new String(Character.toChars(c)), cx[i] + PAD + 1, cy[i] + PAD + ascent);
            p.u0[i] = cx[i] / (float) texW; p.v0[i] = cy[i] / (float) texH;
            p.u1[i] = (cx[i] + cw[i]) / (float) texW; p.v1[i] = (cy[i] + cellH) / (float) texH;
            p.gw[i] = cw[i];
        }
        g.dispose();
        p.w = texW; p.h = texH;
        p.pixels = img.getRGB(0, 0, texW, texH, null, 0, texW);
        p.tex = Gfx.upload(p.pixels, texW, texH, true);
        pages[idx] = p;
        return p;
    }

    /** Blurred copy of a page (alpha box-blur x3 ≈ gaussian) for glow. */
    private int glowTex(Page p) {
        if (p.glowTex >= 0) return p.glowTex;
        int w = p.w, h = p.h, r = Math.max(2, raster / 9);
        int[] a = new int[w * h], t = new int[w * h];
        for (int i = 0; i < a.length; i++) a[i] = p.pixels[i] >>> 24;
        for (int pass = 0; pass < 3; pass++) { blur(a, t, w, h, r, true); blur(t, a, w, h, r, false); }
        int[] out = new int[w * h];
        for (int i = 0; i < out.length; i++) out[i] = (Math.min(255, a[i] * 2) << 24) | 0xFFFFFF;
        p.glowTex = Gfx.upload(out, w, h, true);
        p.pixels = null; // no longer needed
        return p.glowTex;
    }

    private static void blur(int[] src, int[] dst, int w, int h, int r, boolean horiz) {
        int n = horiz ? w : h, lines = horiz ? h : w, div = r * 2 + 1;
        for (int l = 0; l < lines; l++) {
            int sum = 0;
            for (int i = -r; i <= r; i++) sum += src[idx(Math.max(0, Math.min(n - 1, i)), l, w, horiz)];
            for (int i = 0; i < n; i++) {
                dst[idx(i, l, w, horiz)] = sum / div;
                sum += src[idx(Math.min(n - 1, i + r + 1), l, w, horiz)] - src[idx(Math.max(0, i - r), l, w, horiz)];
            }
        }
    }
    private static int idx(int i, int line, int w, boolean horiz) { return horiz ? line * w + i : i * w + line; }

    // ------------------------------------------------------------------ public API (sizes in GUI units)
    private float scale(float size) { return size / raster; }

    public float width(String s, float size) {
        float w = 0;
        for (int i = 0; i < s.length(); ) {
            int c = s.codePointAt(i);
            i += Character.charCount(c);
            if (c == '§' && i < s.length()) { i++; continue; }
            Page p = page(c);
            w += p.adv[c & 255];
        }
        return w * scale(size);
    }

    /** Height of a line at this size. */
    public float height(float size) { init(); return lineH * scale(size); }

    /** Draws text with its top-left at (x, y). */
    public void draw(String s, float x, float y, int color, float size) { render(s, x, y, color, size, false); }

    /** Draws a soft glow of the text (call before draw). */
    public void drawGlow(String s, float x, float y, int color, float size) { render(s, x, y, color, size, true); }

    public void drawShadow(String s, float x, float y, int color, float size) {
        render(s, x + size * 0.07f, y + size * 0.07f, Gfx.alpha(0, (int) ((color >>> 24) * 0.55f)), size, false);
        render(s, x, y, color, size, false);
    }

    private void render(String s, float x, float y, int color, float size, boolean glow) {
        if (s == null || s.isEmpty() || (color >>> 24) == 0) return;
        float k = scale(size);
        float pad = PAD * k;
        // build any missing atlas pages first (texture uploads are not allowed inside glBegin)
        for (int i = 0; i < s.length(); ) {
            int c = s.codePointAt(i);
            i += Character.charCount(c);
            Page p = page(c);
            if (glow) glowTex(p);
        }
        Gl.begin();
        Gfx.color(color);
        int boundTex = -2;
        boolean open = false;
        float cx = x - pad - k, top = y - pad;
        for (int i = 0; i < s.length(); ) {
            int c = s.codePointAt(i);
            i += Character.charCount(c);
            if (c == '§' && i < s.length()) { i++; continue; }
            Page p = page(c);
            int g = c & 255;
            if (p.adv[g] <= 0) continue;
            int tex = glow ? glowTex(p) : p.tex;
            if (tex != boundTex) {
                if (open) GL11.glEnd();
                Gl.bind(tex);
                Gfx.color(color);
                GL11.glBegin(GL11.GL_QUADS);
                open = true;
                boundTex = tex;
            }
            float gx2 = cx + p.gw[g] * k, gy2 = top + (lineH + PAD * 2) * k;
            GL11.glTexCoord2f(p.u0[g], p.v0[g]); GL11.glVertex2f(cx, top);
            GL11.glTexCoord2f(p.u0[g], p.v1[g]); GL11.glVertex2f(cx, gy2);
            GL11.glTexCoord2f(p.u1[g], p.v1[g]); GL11.glVertex2f(gx2, gy2);
            GL11.glTexCoord2f(p.u1[g], p.v0[g]); GL11.glVertex2f(gx2, top);
            cx += p.adv[g] * k;
        }
        if (open) GL11.glEnd();
        Gl.end();
    }
}
