package gg.poison.client.cosmetics;

/**
 * Procedural HD cape textures (pure Java, no AWT, so it is identical on every Minecraft version).
 * Output uses the vanilla 64x32 cape layout scaled by S, so the vanilla cape model (and the
 * elytra on 1.21.4) maps it with no changes.
 */
public final class CapeArt {
    public static final int S = 16, W = 64 * S, H = 32 * S;
    /** Outer face of the cape in texture pixels. */
    public static final int FX = S, FY = S, FW = 10 * S, FH = 16 * S;

    private final int[] px = new int[W * H];
    private float cw, ch; // current paint area size

    public static int[] make(String id) {
        CapeArt a = new CapeArt();
        a.paint(id);
        return a.px;
    }

    // ------------------------------------------------------------------ canvas helpers
    private int ox, oy; // area origin
    private void area(int x, int y, int w, int h) { ox = x; oy = y; cw = w; ch = h; }

    private void put(int x, int y, int c) {
        if (x < 0 || y < 0 || x >= W || y >= H) return;
        int a = c >>> 24;
        if (a == 0) return;
        int i = y * W + x;
        if (a == 255) { px[i] = c; return; }
        int d = px[i];
        float t = a / 255f;
        int r = (int) (((d >> 16) & 255) * (1 - t) + ((c >> 16) & 255) * t);
        int g = (int) (((d >> 8) & 255) * (1 - t) + ((c >> 8) & 255) * t);
        int b = (int) ((d & 255) * (1 - t) + (c & 255) * t);
        px[i] = 0xFF000000 | (r << 16) | (g << 8) | b;
    }
    private void add(int x, int y, int c, float k) {
        if (x < 0 || y < 0 || x >= W || y >= H) return;
        int i = y * W + x, d = px[i];
        int r = Math.min(255, ((d >> 16) & 255) + (int) (((c >> 16) & 255) * k));
        int g = Math.min(255, ((d >> 8) & 255) + (int) (((c >> 8) & 255) * k));
        int b = Math.min(255, (d & 255) + (int) ((c & 255) * k));
        px[i] = 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    interface Shader { int at(float u, float v); }
    /** Fill the current area; u,v in 0..1. */
    private void fill(Shader s) {
        for (int y = 0; y < ch; y++) for (int x = 0; x < cw; x++) put(ox + x, oy + y, s.at((x + 0.5f) / cw, (y + 0.5f) / ch));
    }

    // coordinates below are in area-relative 0..1 units (u across, v down); aspect handled by k
    private float k() { return ch / cw; }
    private int X(float u) { return ox + (int) (u * cw); }
    private int Y(float v) { return oy + (int) (v * ch); }

    private void disc(float cu, float cv, float r, int c) {
        float rp = r * cw;
        int cx = X(cu), cy = Y(cv);
        for (int y = (int) -rp - 1; y <= rp + 1; y++) for (int x = (int) -rp - 1; x <= rp + 1; x++) {
            float d = (float) Math.sqrt(x * x + y * y);
            float cov = Math.max(0, Math.min(1, rp - d + 0.5f));
            if (cov > 0) put(cx + x, cy + y, Pen.a(c, (int) ((c >>> 24) * cov)));
        }
    }
    private void ringp(float cu, float cv, float r, float w, int c) {
        float rp = r * cw, wp = w * cw;
        int cx = X(cu), cy = Y(cv);
        for (int y = (int) (-rp - wp - 1); y <= rp + wp + 1; y++) for (int x = (int) (-rp - wp - 1); x <= rp + wp + 1; x++) {
            float d = Math.abs((float) Math.sqrt(x * x + y * y) - rp);
            float cov = Math.max(0, Math.min(1, wp / 2 - d + 0.5f));
            if (cov > 0) put(cx + x, cy + y, Pen.a(c, (int) ((c >>> 24) * cov)));
        }
    }
    /** Additive soft glow blob. */
    private void glow(float cu, float cv, float r, int c, float k) {
        float rp = r * cw;
        int cx = X(cu), cy = Y(cv);
        for (int y = (int) -rp; y <= rp; y++) for (int x = (int) -rp; x <= rp; x++) {
            float d = (float) Math.sqrt(x * x + y * y) / rp;
            if (d < 1) { float f = (1 - d) * (1 - d); add(cx + x, cy + y, c, f * k); }
        }
    }
    private void rect(float u1, float v1, float u2, float v2, int c) {
        for (int y = Y(v1); y < Y(v2); y++) for (int x = X(u1); x < X(u2); x++) put(x, y, c);
    }
    /** Thick anti-aliased line. */
    private void line(float u1, float v1, float u2, float v2, float w, int c) {
        float x1 = u1 * cw, y1 = v1 * ch, x2 = u2 * cw, y2 = v2 * ch, wp = w * cw / 2;
        int minx = (int) (Math.min(x1, x2) - wp - 2), maxx = (int) (Math.max(x1, x2) + wp + 2);
        int miny = (int) (Math.min(y1, y2) - wp - 2), maxy = (int) (Math.max(y1, y2) + wp + 2);
        float dx = x2 - x1, dy = y2 - y1, len2 = Math.max(1e-4f, dx * dx + dy * dy);
        for (int y = miny; y <= maxy; y++) for (int x = minx; x <= maxx; x++) {
            float t = Math.max(0, Math.min(1, ((x - x1) * dx + (y - y1) * dy) / len2));
            float ex = x1 + t * dx - x, ey = y1 + t * dy - y;
            float d = (float) Math.sqrt(ex * ex + ey * ey);
            float cov = Math.max(0, Math.min(1, wp - d + 0.5f));
            if (cov > 0) put(ox + x, oy + y, Pen.a(c, (int) ((c >>> 24) * cov)));
        }
    }
    /** Filled polygon (even-odd, 4x vertical supersampling for smooth edges). */
    private void poly(float[] uv, int c) {
        int n = uv.length / 2;
        float[] xs = new float[n], ys = new float[n];
        float miny = 1e9f, maxy = -1e9f;
        for (int i = 0; i < n; i++) { xs[i] = uv[i * 2] * cw; ys[i] = uv[i * 2 + 1] * ch; miny = Math.min(miny, ys[i]); maxy = Math.max(maxy, ys[i]); }
        float[] hits = new float[n];
        float[] cov = new float[(int) cw + 2];
        for (int y = (int) miny; y <= (int) maxy + 1; y++) {
            java.util.Arrays.fill(cov, 0);
            for (int sub = 0; sub < 4; sub++) {
                float sy = y + (sub + 0.5f) / 4f;
                int h = 0;
                for (int i = 0, j = n - 1; i < n; j = i++) {
                    if ((ys[i] > sy) != (ys[j] > sy)) hits[h++] = xs[j] + (sy - ys[j]) * (xs[i] - xs[j]) / (ys[i] - ys[j]);
                }
                java.util.Arrays.sort(hits, 0, h);
                for (int i = 0; i + 1 < h; i += 2) {
                    int a = Math.max(0, (int) Math.floor(hits[i])), b = Math.min((int) cw, (int) Math.ceil(hits[i + 1]));
                    for (int x = a; x < b; x++) {
                        float l = Math.max(hits[i], x), r = Math.min(hits[i + 1], x + 1);
                        if (r > l) cov[x] += (r - l) / 4f;
                    }
                }
            }
            for (int x = 0; x < cw; x++) if (cov[x] > 0) put(ox + x, oy + y, Pen.a(c, (int) ((c >>> 24) * Math.min(1, cov[x]))));
        }
    }
    private void star(float cu, float cv, float r, int points, float inner, float rot, int c) {
        float[] p = new float[points * 4];
        float k = k();
        for (int i = 0; i < points * 2; i++) {
            double a = rot + Math.PI * i / points - Math.PI / 2;
            float rr = i % 2 == 0 ? r : r * inner;
            p[i * 2] = cu + (float) Math.cos(a) * rr;
            p[i * 2 + 1] = cv + (float) Math.sin(a) * rr / k;
        }
        poly(p, c);
    }

    // ------------------------------------------------------------------ noise
    private static float hash(int x, int y) {
        int h = x * 374761393 + y * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFFFF) / (float) 0xFFFFFF;
    }
    private static float noise(float x, float y) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
        float fx = x - xi, fy = y - yi;
        fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy);
        float a = hash(xi, yi), b = hash(xi + 1, yi), c = hash(xi, yi + 1), d = hash(xi + 1, yi + 1);
        return a + (b - a) * fx + (c - a) * fy + (a - b - c + d) * fx * fy;
    }
    private static float fbm(float x, float y, int oct) {
        float s = 0, amp = 0.5f, f = 1;
        for (int i = 0; i < oct; i++) { s += noise(x * f, y * f) * amp; f *= 2.03f; amp *= 0.5f; }
        return s;
    }
    private static int grad(float t, int... cols) {
        t = Math.max(0, Math.min(0.9999f, t)) * (cols.length - 1);
        int i = (int) t;
        return Pen.mix(cols[i], cols[i + 1], t - i);
    }
    private void stars(int n, int seed, int c) {
        for (int i = 0; i < n; i++) {
            float u = hash(i, seed), v = hash(seed, i * 7 + 3), s = hash(i * 13, seed + 5);
            if (s > 0.93f) { glow(u, v, 0.05f, c, 0.6f); star(u, v, 0.035f, 4, 0.25f, 0, c); }
            else put(X(u), Y(v), Pen.a(c, (int) (120 + 135 * s)));
        }
    }

    // ------------------------------------------------------------------ 5x7 pixel font
    private static final String GL = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789!$";
    private static final long[] FONT = {
        0x0E11111F111111L, 0x1E11111E11111EL, 0x0E11101010110EL, 0x1E11111111111EL, 0x1F10101E10101FL, 0x1F10101E101010L, 0x0E11101711110FL, 0x1111111F111111L, 0x0E04040404040EL, 0x0702020202120CL, 0x11121418141211L, 0x1010101010101FL, 0x111B1515111111L, 0x11111915131111L, 0x0E11111111110EL, 0x1E11111E101010L, 0x0E11111115120DL, 0x1E11111E141211L, 0x0F10100E01011EL, 0x1F040404040404L, 0x1111111111110EL, 0x11111111110A04L, 0x1111111515150AL, 0x11110A040A1111L, 0x11110A04040404L, 0x1F01020408101FL, 0x0E11131519110EL, 0x040C040404040EL, 0x0E11010204081FL, 0x1F02040201110EL, 0x02060A121F0202L, 0x1F101E0101110EL, 0x0608101E11110EL, 0x1F010204080808L, 0x0E11110E11110EL, 0x0E11110F01020CL, 0x04040404040004L, 0x040F140E051E04L };
    /** Draws text centred at (cu, cv); size = glyph height in area-height units. */
    private void text(String s, float cu, float cv, float size, int c) {
        float ph = Math.max(1, Math.round(size * ch / 7f)); // whole pixels keep glyphs crisp
        float tw = s.length() * 6 * ph - ph;
        float x0 = cu * cw - tw / 2, y0 = cv * ch - size * ch / 2;
        for (int n = 0; n < s.length(); n++) {
            int gi = GL.indexOf(Character.toUpperCase(s.charAt(n)));
            if (gi < 0) continue;
            long g = FONT[gi];
            for (int row = 0; row < 7; row++) {
                int bits = (int) ((g >> ((6 - row) * 8)) & 0x1F);
                for (int col = 0; col < 5; col++) if ((bits & (0x10 >> col)) != 0) {
                    float x = x0 + (n * 6 + col) * ph, y = y0 + row * ph;
                    for (int yy = (int) y; yy < (int) (y + ph); yy++) for (int xx = (int) x; xx < (int) (x + ph); xx++) put(ox + xx, oy + yy, c);
                }
            }
        }
    }
    private void glowText(String s, float cu, float cv, float size, int c, int glowC) {
        // cheap glow: offset copies at low alpha, then the crisp text
        for (int r = 3; r >= 1; r--) {
            float o = r * 0.006f;
            int gc = Pen.a(glowC, 40);
            text(s, cu - o, cv, size, gc); text(s, cu + o, cv, size, gc); text(s, cu, cv - o / k(), size, gc); text(s, cu, cv + o / k(), size, gc);
        }
        text(s, cu, cv, size, c);
    }

    // ------------------------------------------------------------------ main
    private void paint(String id) {
        // whole texture (inner side, edges, elytra) gets a darker version of the base design
        area(0, 0, W, H);
        int[] pal = palette(id);
        fill((u, v) -> grad(v + 0.1f * noise(u * 8, v * 8), Pen.shade(pal[0], 0.45f), Pen.shade(pal[1], 0.35f)));
        area(FX, FY, FW, FH);
        design(id, pal);
        // elytra (1.21.4): copy the front design into the elytra region (22,0)-(46,22)
        for (int y = 0; y < 22 * S; y++) for (int x = 0; x < 24 * S; x++) {
            int sx = FX + (int) (x / (24f * S) * FW), sy = FY + (int) (y / (22f * S) * FH);
            px[y * W + 22 * S + x] = px[sy * W + sx];
        }
        // fine border on the outer face
        area(FX, FY, FW, FH);
        int edge = Pen.a(pal[2], 200);
        rect(0, 0, 1, 0.006f, edge); rect(0, 0.994f, 1, 1, edge); rect(0, 0, 0.01f, 1, edge); rect(0.99f, 0, 1, 1, edge);
    }

    static int[] palette(String id) {
        switch (id) {
            case "btc": return new int[] { 0xFF2A1600, 0xFF0B0602, 0xFFF7931A };
            case "eth": return new int[] { 0xFF1B1F3B, 0xFF080A18, 0xFF8C9EFF };
            case "sol": return new int[] { 0xFF10061F, 0xFF03100D, 0xFF14F195 };
            case "hodl": return new int[] { 0xFF0B1A10, 0xFF020604, 0xFF00FF9D };
            case "diamondhands": return new int[] { 0xFF06182A, 0xFF02060E, 0xFF6FE7FF };
            case "moon": return new int[] { 0xFF0C0A2A, 0xFF020208, 0xFFFFE27A };
            case "bull": return new int[] { 0xFF04140A, 0xFF010402, 0xFF22FF7A };
            case "bear": return new int[] { 0xFF1A0406, 0xFF050102, 0xFFFF3B4E };
            case "blockchain": return new int[] { 0xFF06121E, 0xFF020407, 0xFF2EC5FF };
            case "satoshi": return new int[] { 0xFF2B1D02, 0xFF0A0600, 0xFFFFD34D };
            case "galaxy": return new int[] { 0xFF140726, 0xFF02020A, 0xFFB57BFF };
            case "aurora": return new int[] { 0xFF041A1A, 0xFF020612, 0xFF3CFFB4 };
            case "synthwave": return new int[] { 0xFF2A0636, 0xFF06020E, 0xFFFF4FD8 };
            case "matrix": return new int[] { 0xFF021006, 0xFF000300, 0xFF2BFF4F };
            case "lava": return new int[] { 0xFF2A0800, 0xFF080100, 0xFFFF6A00 };
            case "ocean": return new int[] { 0xFF03243A, 0xFF010810, 0xFF39D5FF };
            case "sakura": return new int[] { 0xFF2A0E1C, 0xFF0B0408, 0xFFFFA6D2 };
            case "toxic": return new int[] { 0xFF0E1A02, 0xFF030600, 0xFFB6FF00 };
            case "inferno": return new int[] { 0xFF200400, 0xFF060000, 0xFFFF8A00 };
            case "frost": return new int[] { 0xFF0C2236, 0xFF040A14, 0xFFBFF3FF };
            case "neongrid": return new int[] { 0xFF0A0418, 0xFF020108, 0xFF00E5FF };
            case "carbon": return new int[] { 0xFF1A1A1E, 0xFF060608, 0xFFFF2E4D };
            case "dragon": return new int[] { 0xFF1A0306, 0xFF050102, 0xFFFF3030 };
            case "void": return new int[] { 0xFF08020F, 0xFF000000, 0xFF9D4DFF };
            case "rainbow": return new int[] { 0xFF1A1A1A, 0xFF050505, 0xFFFFFFFF };
            case "lightning": return new int[] { 0xFF0E0A26, 0xFF020208, 0xFF7FD8FF };
            case "racing": return new int[] { 0xFF161616, 0xFF050505, 0xFFFF2020 };
            default: return new int[] { 0xFF0A0A0A, 0xFF000000, 0xFFB45CFF }; // xx
        }
    }

    private void design(String id, int[] p) {
        final int base = p[0], dark = p[1], acc = p[2];
        switch (id) {
            case "btc": {
                fill((u, v) -> grad(v + 0.15f * fbm(u * 4, v * 4, 3), Pen.shade(acc, 0.32f), dark, 0xFF000000));
                for (int i = 0; i < 14; i++) { float x = hash(i, 9) ; line(x, 0, x + 0.05f, 1, 0.004f, Pen.a(acc, 50)); }
                glow(0.5f, 0.42f, 0.55f, acc, 0.55f);
                disc(0.5f, 0.42f, 0.36f, 0xFFF7931A);
                ringp(0.5f, 0.42f, 0.33f, 0.025f, 0xFFFFC46B);
                disc(0.5f, 0.42f, 0.29f, 0xFFE07F0E);
                bitcoin(0.5f, 0.42f, 0.36f, 0xFFFFFFFF);
                text("BITCOIN", 0.5f, 0.78f, 0.045f, 0xFFF7931A);
                text("21M", 0.5f, 0.86f, 0.03f, 0xAAFFFFFF);
                break;
            }
            case "satoshi": {
                fill((u, v) -> grad(v, 0xFF3A2500, 0xFF120A00));
                for (int i = 0; i < 40; i++) disc(hash(i, 3), hash(3, i), 0.04f + 0.04f * hash(i, i), Pen.a(0xFFFFC23D, 40 + (int) (80 * hash(i, 7))));
                glow(0.5f, 0.45f, 0.6f, 0xFFFFD34D, 0.6f);
                disc(0.5f, 0.45f, 0.4f, 0xFFB8860B);
                disc(0.5f, 0.45f, 0.37f, 0xFFFFD34D);
                ringp(0.5f, 0.45f, 0.3f, 0.012f, 0xFFB8860B);
                for (int i = 0; i < 36; i++) { double a = i * Math.PI / 18; line(0.5f + (float) Math.cos(a) * 0.33f, 0.45f + (float) Math.sin(a) * 0.33f / k(), 0.5f + (float) Math.cos(a) * 0.36f, 0.45f + (float) Math.sin(a) * 0.36f / k(), 0.008f, 0xFFB8860B); }
                bitcoin(0.5f, 0.45f, 0.3f, 0xFF8A5A00);
                text("SATOSHI", 0.5f, 0.82f, 0.04f, 0xFFFFE08A);
                break;
            }
            case "eth": {
                fill((u, v) -> grad(v, 0xFF2B2F5C, 0xFF0A0C1E, 0xFF000000));
                for (int i = 0; i < 9; i++) line(0, i / 8f, 1, i / 8f + 0.2f, 0.003f, 0x30A0B0FF);
                glow(0.5f, 0.45f, 0.5f, 0xFF8C9EFF, 0.6f);
                float k = k();
                poly(new float[] { 0.5f, 0.12f, 0.78f, 0.45f, 0.5f, 0.56f, 0.22f, 0.45f }, 0xFF8C9EFF);
                poly(new float[] { 0.5f, 0.12f, 0.5f, 0.56f, 0.22f, 0.45f }, 0xFFC5CEFF);
                poly(new float[] { 0.5f, 0.6f, 0.78f, 0.49f, 0.5f, 0.86f, 0.22f, 0.49f }, 0xFF6274D9);
                poly(new float[] { 0.5f, 0.6f, 0.5f, 0.86f, 0.22f, 0.49f }, 0xFF9AA8FF);
                text("ETHEREUM", 0.5f, 0.93f, 0.032f, 0xFFC5CEFF);
                break;
            }
            case "sol": {
                fill((u, v) -> grad(u * 0.5f + v * 0.5f, 0xFF1A0833, 0xFF050512, 0xFF02140F));
                for (int i = 0; i < 3; i++) {
                    float y = 0.3f + i * 0.17f;
                    int c = grad(i / 2f, 0xFF9945FF, 0xFF43B4CA, 0xFF14F195);
                    glow(0.5f, y + 0.03f, 0.35f, c, 0.25f);
                    if (i == 1) poly(new float[] { 0.2f, y, 0.68f, y, 0.8f, y + 0.07f, 0.32f, y + 0.07f }, c);
                    else poly(new float[] { 0.32f, y, 0.8f, y, 0.68f, y + 0.07f, 0.2f, y + 0.07f }, c);
                }
                text("SOLANA", 0.5f, 0.86f, 0.04f, 0xFF14F195);
                break;
            }
            case "hodl": {
                fill((u, v) -> grad(v, 0xFF06140B, 0xFF000000));
                chart(0.1f, 0.2f, 0.9f, 0.62f, true, 0xFF00FF9D);
                glowText("HODL", 0.5f, 0.74f, 0.09f, 0xFFFFFFFF, 0xFF00FF9D);
                text("SINCE BLOCK 0", 0.5f, 0.85f, 0.025f, 0xAA00FF9D);
                break;
            }
            case "diamondhands": {
                fill((u, v) -> grad(v + 0.2f * fbm(u * 3, v * 3, 3), 0xFF0B2A44, 0xFF02060E));
                glow(0.5f, 0.42f, 0.55f, 0xFF6FE7FF, 0.7f);
                float cx = 0.5f, cy = 0.42f;
                poly(new float[] { cx - 0.3f, cy - 0.08f, cx - 0.18f, cy - 0.2f, cx + 0.18f, cy - 0.2f, cx + 0.3f, cy - 0.08f, cx, cy + 0.22f }, 0xFF6FE7FF);
                poly(new float[] { cx - 0.3f, cy - 0.08f, cx + 0.3f, cy - 0.08f, cx, cy + 0.22f }, 0xFF39BDE8);
                poly(new float[] { cx - 0.18f, cy - 0.2f, cx - 0.06f, cy - 0.08f, cx - 0.3f, cy - 0.08f }, 0xFFB8F6FF);
                poly(new float[] { cx + 0.06f, cy - 0.2f, cx + 0.18f, cy - 0.2f, cx + 0.3f, cy - 0.08f, cx + 0.06f, cy - 0.08f }, 0xFFA2EEFF);
                poly(new float[] { cx - 0.06f, cy - 0.08f, cx + 0.06f, cy - 0.08f, cx, cy + 0.22f }, 0xFFD9FBFF);
                line(cx - 0.3f, cy - 0.08f, cx + 0.3f, cy - 0.08f, 0.006f, 0xFFFFFFFF);
                for (int i = 0; i < 6; i++) { float a = hash(i, 4), b = hash(4, i); star(0.15f + a * 0.7f, 0.12f + b * 0.6f, 0.03f, 4, 0.2f, 0, 0xFFFFFFFF); }
                glowText("DIAMOND", 0.5f, 0.74f, 0.045f, 0xFFFFFFFF, 0xFF6FE7FF);
                glowText("HANDS", 0.5f, 0.81f, 0.045f, 0xFFFFFFFF, 0xFF6FE7FF);
                break;
            }
            case "moon": {
                fill((u, v) -> grad(v, 0xFF161040, 0xFF070418, 0xFF000000));
                stars(160, 11, 0xFFFFFFFF);
                glow(0.68f, 0.2f, 0.3f, 0xFFFFE27A, 0.5f);
                disc(0.68f, 0.2f, 0.17f, 0xFFFFE9A8);
                disc(0.62f, 0.18f, 0.16f, 0xFF161040);
                // rocket
                float rx = 0.38f, ry = 0.6f;
                line(rx - 0.02f, ry + 0.12f, rx - 0.12f, ry + 0.33f, 0.06f, 0x80FF8A00);
                line(rx - 0.02f, ry + 0.1f, rx - 0.09f, ry + 0.26f, 0.04f, 0xC0FFD000);
                poly(new float[] { rx, ry - 0.16f, rx + 0.07f, ry - 0.02f, rx + 0.05f, ry + 0.12f, rx - 0.05f, ry + 0.12f, rx - 0.07f, ry - 0.02f }, 0xFFEDEDF5);
                poly(new float[] { rx - 0.05f, ry + 0.05f, rx - 0.12f, ry + 0.14f, rx - 0.05f, ry + 0.12f }, 0xFFFF3B4E);
                poly(new float[] { rx + 0.05f, ry + 0.05f, rx + 0.12f, ry + 0.14f, rx + 0.05f, ry + 0.12f }, 0xFFFF3B4E);
                disc(rx, ry - 0.02f, 0.03f, 0xFF39D5FF);
                glowText("TO THE MOON", 0.5f, 0.9f, 0.032f, 0xFFFFE27A, 0xFFFFE27A);
                break;
            }
            case "bull": {
                fill((u, v) -> grad(v, 0xFF052614, 0xFF000000));
                grid(0x2022FF7A);
                candles(true);
                glowText("BULL RUN", 0.5f, 0.88f, 0.045f, 0xFFFFFFFF, 0xFF22FF7A);
                break;
            }
            case "bear": {
                fill((u, v) -> grad(v, 0xFF26050A, 0xFF000000));
                grid(0x20FF3B4E);
                candles(false);
                glowText("BEAR MARKET", 0.5f, 0.88f, 0.034f, 0xFFFFFFFF, 0xFFFF3B4E);
                break;
            }
            case "blockchain": {
                fill((u, v) -> grad(v, 0xFF08182A, 0xFF010306));
                float k = k();
                float[][] nodes = new float[12][];
                for (int i = 0; i < 12; i++) nodes[i] = new float[] { 0.18f + 0.64f * (i % 3) / 2f, 0.1f + 0.75f * (i / 3) / 3f };
                for (int i = 0; i < 12; i++) {
                    if (i % 3 < 2) line(nodes[i][0], nodes[i][1], nodes[i + 1][0], nodes[i + 1][1], 0.012f, 0xA02EC5FF);
                    if (i + 3 < 12) line(nodes[i][0], nodes[i][1], nodes[i + 3][0], nodes[i + 3][1], 0.012f, 0x602EC5FF);
                }
                for (int i = 0; i < 12; i++) {
                    float x = nodes[i][0], y = nodes[i][1], s = 0.08f;
                    glow(x, y, 0.13f, 0xFF2EC5FF, 0.35f);
                    // isometric cube
                    poly(new float[] { x, y - s / k, x + s, y - s / (2 * k), x, y, x - s, y - s / (2 * k) }, 0xFF8BE3FF);
                    poly(new float[] { x - s, y - s / (2 * k), x, y, x, y + s / k, x - s, y + s / (2 * k) }, 0xFF2EA7E0);
                    poly(new float[] { x + s, y - s / (2 * k), x, y, x, y + s / k, x + s, y + s / (2 * k) }, 0xFF17709C);
                }
                text("BLOCKCHAIN", 0.5f, 0.95f, 0.028f, 0xFF8BE3FF);
                break;
            }
            case "galaxy": {
                fill((u, v) -> {
                    float dx = u - 0.5f, dy = (v - 0.45f) * 1.6f;
                    float r = (float) Math.sqrt(dx * dx + dy * dy), a = (float) Math.atan2(dy, dx);
                    float arm = (float) Math.pow(0.5 + 0.5 * Math.sin(a * 2 + r * 14), 3) * Math.max(0, 1 - r * 1.6f);
                    float n = fbm(u * 5, v * 5, 4);
                    return grad(Math.min(1, arm * 0.9f + n * 0.35f + Math.max(0, 0.25f - r) * 2), 0xFF02020A, 0xFF2A0E5C, 0xFFB57BFF, 0xFFFFE0FF);
                });
                stars(220, 5, 0xFFFFFFFF);
                glow(0.5f, 0.45f, 0.2f, 0xFFFFE0FF, 0.8f);
                break;
            }
            case "aurora": {
                fill((u, v) -> {
                    float w1 = (float) Math.sin(u * 7 + fbm(u * 3, v * 2, 3) * 6) * 0.08f;
                    float band = Math.max(0, 1 - Math.abs(v - 0.35f - w1) * 6) * (0.6f + 0.4f * fbm(u * 10, v * 3, 3));
                    float band2 = Math.max(0, 1 - Math.abs(v - 0.55f + w1) * 9) * 0.6f;
                    int sky = grad(v, 0xFF041226, 0xFF010309);
                    int c = Pen.mix(sky, 0xFF3CFFB4, band);
                    return Pen.mix(c, 0xFFB45CFF, band2 * 0.8f);
                });
                stars(90, 7, 0xFFDFFFF5);
                mountains(0xFF020408, 0.82f);
                break;
            }
            case "synthwave": {
                fill((u, v) -> grad(v * 1.6f, 0xFF12002A, 0xFF5C0A6E, 0xFFFF4F8A));
                stars(70, 2, 0xFFFFFFFF);
                float cy = 0.47f;
                glow(0.5f, cy, 0.45f, 0xFFFF4FD8, 0.45f);
                for (int y = Y(cy - 0.2f); y < Y(cy + 0.1f); y++) {
                    float vv = (y - oy) / ch;
                    float t = (vv - (cy - 0.2f)) / 0.3f;
                    if (vv > cy - 0.05f && ((int) ((vv - cy) * 160)) % 3 == 0) continue;
                    for (int x = 0; x < cw; x++) {
                        float dx = (x + 0.5f) / cw - 0.5f, dy = (vv - cy) * k();
                        if (dx * dx + dy * dy < 0.3f * 0.3f) put(ox + x, y, grad(t, 0xFFFFE45C, 0xFFFF7A3D, 0xFFFF2E9A));
                    }
                }
                rect(0, 0.6f, 1, 1, 0xFF0A0016);
                for (int i = 0; i <= 12; i++) line(0.5f, 0.6f, -0.9f + i * 0.233f, 1.0f, 0.005f, 0xFFFF4FD8);
                for (int i = 0; i < 8; i++) { float y = 0.6f + 0.4f * (float) Math.pow(i / 8f, 1.8); line(0, y, 1, y, 0.005f, 0xFFFF4FD8); }
                line(0, 0.6f, 1, 0.6f, 0.012f, 0xFFFFB3F0);
                break;
            }
            case "matrix": {
                fill((u, v) -> 0xFF000400);
                int cols = 18;
                for (int c = 0; c < cols; c++) {
                    float head = hash(c, 1), len = 0.3f + 0.5f * hash(1, c);
                    for (int r = 0; r < 34; r++) {
                        float v = r / 34f;
                        float d = (head - v + 1) % 1;
                        if (d > len) continue;
                        float b = 1 - d / len;
                        int col = d < 0.03f ? 0xFFD8FFE0 : Pen.a(0xFF2BFF4F, (int) (255 * b));
                        char ch = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ".charAt((int) (hash(c * 31, r) * 36));
                        text(String.valueOf(ch), (c + 0.5f) / cols, v + 0.015f, 0.022f, col);
                    }
                }
                break;
            }
            case "lava": {
                fill((u, v) -> {
                    float n = fbm(u * 6, v * 9, 5);
                    float cracks = Math.max(0, 1 - Math.abs(n - 0.5f) * 14);
                    int rock = grad(fbm(u * 14, v * 20, 3), 0xFF0E0402, 0xFF2A0E06);
                    return Pen.mix(rock, grad(cracks, 0xFFFF2A00, 0xFFFF8A00, 0xFFFFF0A0), cracks);
                });
                break;
            }
            case "ocean": {
                fill((u, v) -> {
                    float wave = (float) Math.sin(u * 14 + v * 4 + fbm(u * 4, v * 4, 3) * 8);
                    float foam = Math.max(0, wave - 0.85f) * 6;
                    return Pen.mix(grad(v, 0xFF0B5C8A, 0xFF03243A, 0xFF010810), 0xFFBFF6FF, foam * (1 - v));
                });
                for (int i = 0; i < 30; i++) ringp(hash(i, 21), hash(21, i), 0.01f + 0.02f * hash(i, 2), 0.004f, 0x80BFF6FF);
                break;
            }
            case "sakura": {
                fill((u, v) -> grad(v, 0xFF3A1430, 0xFF14060F));
                glow(0.75f, 0.2f, 0.3f, 0xFFFFC3E0, 0.35f);
                disc(0.75f, 0.2f, 0.12f, 0xFFFFE6F2);
                line(0.0f, 0.75f, 0.55f, 0.45f, 0.035f, 0xFF2A140E);
                line(0.3f, 0.6f, 0.45f, 0.75f, 0.02f, 0xFF2A140E);
                line(0.55f, 0.45f, 0.9f, 0.4f, 0.02f, 0xFF2A140E);
                for (int i = 0; i < 70; i++) {
                    float u = hash(i, 33), v = hash(33, i);
                    flower(u, v, 0.02f + 0.025f * hash(i, 1), i % 4 == 0 ? 0xFFFFFFFF : 0xFFFFA6D2);
                }
                break;
            }
            case "toxic": {
                fill((u, v) -> grad(v + 0.2f * fbm(u * 5, v * 5, 3), 0xFF1A2E04, 0xFF020400));
                for (int i = 0; i < 10; i++) { float x = 0.05f + 0.1f * i; line(x, 0, x, 0.15f + 0.25f * hash(i, 8), 0.025f, 0xC0B6FF00); disc(x, 0.15f + 0.25f * hash(i, 8), 0.018f, 0xFFB6FF00); }
                glow(0.5f, 0.5f, 0.45f, 0xFFB6FF00, 0.4f);
                biohazard(0.5f, 0.5f, 0.3f, 0xFFB6FF00);
                text("TOXIC", 0.5f, 0.86f, 0.05f, 0xFFB6FF00);
                break;
            }
            case "inferno": {
                fill((u, v) -> {
                    float n = fbm(u * 5, v * 4 - 0f, 5);
                    float f = Math.max(0, (v * 1.2f - 0.15f) + (n - 0.5f) * 0.9f);
                    return grad(Math.min(1, f), 0xFF060000, 0xFF5A0A00, 0xFFFF4A00, 0xFFFFC040, 0xFFFFF6D0);
                });
                break;
            }
            case "frost": {
                fill((u, v) -> grad(v + 0.15f * fbm(u * 6, v * 6, 4), 0xFF2A5C80, 0xFF0C2236, 0xFF040A14));
                for (int i = 0; i < 9; i++) snowflake(hash(i, 44), 0.1f + 0.8f * hash(44, i), 0.05f + 0.08f * hash(i, 4), 0xE0E6FBFF);
                snowflake(0.5f, 0.45f, 0.25f, 0xFFFFFFFF);
                glow(0.5f, 0.45f, 0.35f, 0xFFBFF3FF, 0.35f);
                break;
            }
            case "neongrid": {
                fill((u, v) -> grad(v, 0xFF0A0418, 0xFF000000));
                for (int i = 0; i <= 10; i++) { line(i / 10f, 0, i / 10f, 1, 0.004f, 0x8000E5FF); }
                for (int i = 0; i <= 16; i++) { line(0, i / 16f, 1, i / 16f, 0.004f, 0x80FF3DF0); }
                for (int i = 0; i < 14; i++) glow(Math.round(hash(i, 6) * 10) / 10f, Math.round(hash(6, i) * 16) / 16f, 0.08f, i % 2 == 0 ? 0xFF00E5FF : 0xFFFF3DF0, 0.8f);
                glowText("XX", 0.5f, 0.45f, 0.12f, 0xFFFFFFFF, 0xFF00E5FF);
                break;
            }
            case "carbon": {
                fill((u, v) -> {
                    int x = (int) (u * 40), y = (int) (v * 64);
                    boolean a = ((x + y / 2) % 2) == 0;
                    float fu = u * 40 - x, fv = v * 64 - y;
                    float sh = a ? 0.6f + 0.4f * (float) Math.sin(fu * Math.PI) : 0.5f + 0.3f * (float) Math.sin(fv * Math.PI);
                    return Pen.shade(0xFF2A2A30, sh);
                });
                rect(0.44f, 0, 0.56f, 1, 0xFFFF2E4D);
                rect(0.46f, 0, 0.54f, 1, 0xFFFF5A72);
                break;
            }
            case "dragon": {
                fill((u, v) -> {
                    float su = u * 10, sv = v * 22;
                    int row = (int) sv;
                    float fx = su + (row % 2) * 0.5f, fy = sv - row;
                    float cx = fx - (float) Math.floor(fx) - 0.5f, cy = fy;
                    float d = (float) Math.sqrt(cx * cx * 1.4f + cy * cy);
                    float sc = Math.max(0, 1 - d);
                    return grad(sc * 0.9f + 0.1f * fbm(u * 8, v * 8, 2), 0xFF0A0102, 0xFF5A0A10, 0xFFFF3030, 0xFFFFB070);
                });
                break;
            }
            case "void": {
                fill((u, v) -> {
                    float dx = u - 0.5f, dy = (v - 0.5f) * 1.6f;
                    float r = (float) Math.sqrt(dx * dx + dy * dy), a = (float) Math.atan2(dy, dx);
                    float sw = (float) Math.pow(0.5 + 0.5 * Math.sin(a * 3 - r * 22 + fbm(u * 4, v * 4, 3) * 4), 4) * Math.max(0, 1 - r * 2);
                    return grad(sw, 0xFF000000, 0xFF2A0A52, 0xFF9D4DFF, 0xFFE8D0FF);
                });
                disc(0.5f, 0.5f, 0.06f, 0xFF000000);
                ringp(0.5f, 0.5f, 0.065f, 0.01f, 0xFFE8D0FF);
                stars(80, 9, 0xFFE8D0FF);
                break;
            }
            case "rainbow": {
                fill((u, v) -> Pen.hsv(((v * 1.2f + u * 0.3f) % 1f), 0.85f, 1f));
                for (int i = 0; i < 8; i++) line(0, i / 7f, 1, i / 7f - 0.1f, 0.006f, 0x40FFFFFF);
                break;
            }
            case "lightning": {
                fill((u, v) -> grad(v + 0.25f * fbm(u * 3, v * 3, 4), 0xFF1E1650, 0xFF0A0826, 0xFF020208));
                bolt(0.55f, 0.02f, 0.4f, 0.98f, 7, 0xFF7FD8FF);
                bolt(0.3f, 0.1f, 0.15f, 0.5f, 3, 0xFF7FD8FF);
                bolt(0.8f, 0.2f, 0.95f, 0.55f, 4, 0xFF7FD8FF);
                break;
            }
            case "racing": {
                fill((u, v) -> 0xFF101010);
                for (int y = 0; y < 6; y++) for (int x = 0; x < 6; x++) if ((x + y) % 2 == 0) rect(x / 6f, y / 6f * 0.3f, (x + 1) / 6f, (y + 1) / 6f * 0.3f, 0xFFF2F2F2);
                rect(0.3f, 0.3f, 0.42f, 1, 0xFFFF2020);
                rect(0.58f, 0.3f, 0.7f, 1, 0xFFFF2020);
                text("00", 0.5f, 0.62f, 0.12f, 0xFFFFFFFF);
                break;
            }
            default: { // xx signature
                fill((u, v) -> grad(v, 0xFF0C0612, 0xFF000000));
                for (int i = 0; i < 26; i++) line(0, i / 25f, 1, i / 25f, 0.002f, 0x14FFFFFF);
                glow(0.5f, 0.42f, 0.6f, 0xFFB45CFF, 0.5f);
                glow(0.5f, 0.42f, 0.35f, 0xFFFF3DF0, 0.35f);
                float k = k();
                line(0.2f, 0.25f, 0.45f, 0.6f, 0.07f, 0xFFFFFFFF);
                line(0.45f, 0.25f, 0.2f, 0.6f, 0.07f, 0xFFFFFFFF);
                line(0.55f, 0.25f, 0.8f, 0.6f, 0.07f, 0xFFFFFFFF);
                line(0.8f, 0.25f, 0.55f, 0.6f, 0.07f, 0xFFFFFFFF);
                text("CLIENT", 0.5f, 0.74f, 0.04f, 0xFFB45CFF);
                break;
            }
        }
    }

    // ------------------------------------------------------------------ motifs
    private void bitcoin(float cx, float cy, float r, int c) {
        float k = k(), h = r * 0.62f, w = r * 0.42f;
        float x0 = cx - w * 0.55f, top = cy - h / k * 0.7f, bot = cy + h / k * 0.7f, mid = cy;
        float t = r * 0.11f;
        line(x0, top, x0, bot, t, c);
        line(x0, top, cx + w * 0.15f, top, t, c);
        line(x0, mid, cx + w * 0.25f, mid, t, c);
        line(x0, bot, cx + w * 0.25f, bot, t, c);
        // bowls
        for (int i = 0; i <= 10; i++) {
            double a1 = -Math.PI / 2 + Math.PI * i / 10, a2 = -Math.PI / 2 + Math.PI * (i + 1) / 10;
            float ry1 = (mid - top) / 2, ry2 = (bot - mid) / 2;
            if (i < 10) {
                line(cx + w * 0.15f + (float) Math.cos(a1) * w * 0.55f, top + ry1 + (float) Math.sin(a1) * ry1, cx + w * 0.15f + (float) Math.cos(a2) * w * 0.55f, top + ry1 + (float) Math.sin(a2) * ry1, t, c);
                line(cx + w * 0.25f + (float) Math.cos(a1) * w * 0.65f, mid + ry2 + (float) Math.sin(a1) * ry2, cx + w * 0.25f + (float) Math.cos(a2) * w * 0.65f, mid + ry2 + (float) Math.sin(a2) * ry2, t, c);
            }
        }
        float s = r * 0.1f;
        line(x0 + w * 0.3f, top - s * 1.6f / k, x0 + w * 0.3f, top, t * 0.8f, c);
        line(x0 + w * 0.75f, top - s * 1.6f / k, x0 + w * 0.75f, top, t * 0.8f, c);
        line(x0 + w * 0.3f, bot, x0 + w * 0.3f, bot + s * 1.6f / k, t * 0.8f, c);
        line(x0 + w * 0.75f, bot, x0 + w * 0.75f, bot + s * 1.6f / k, t * 0.8f, c);
    }
    private void chart(float x1, float y1, float x2, float y2, boolean up, int c) {
        int n = 24;
        float prevX = x1, prevY = y2;
        float val = 0.1f;
        for (int i = 1; i <= n; i++) {
            val += (hash(i, 77) - (up ? 0.3f : 0.7f)) * 0.12f;
            val = Math.max(0, Math.min(1, val));
            float x = x1 + (x2 - x1) * i / n, y = y2 - (y2 - y1) * val;
            for (int yy = Y(y); yy < Y(y2); yy++) { int xx = X(x); for (int q = X(prevX); q < xx; q++) put(q, yy, Pen.a(c, 18)); }
            line(prevX, prevY, x, y, 0.012f, c);
            prevX = x; prevY = y;
        }
        glow(prevX, prevY, 0.06f, c, 1f);
        disc(prevX, prevY, 0.015f, 0xFFFFFFFF);
    }
    private void grid(int c) {
        for (int i = 0; i <= 10; i++) line(0, i / 10f, 1, i / 10f, 0.003f, c);
        for (int i = 0; i <= 6; i++) line(i / 6f, 0, i / 6f, 1, 0.003f, c);
    }
    private void candles(boolean bull) {
        int n = 9;
        float price = bull ? 0.78f : 0.2f;
        for (int i = 0; i < n; i++) {
            boolean green = bull ? hash(i, 5) > 0.25f : hash(i, 5) < 0.25f;
            float move = (0.04f + 0.06f * hash(i, 6)) * (green ? -1 : 1);
            float open = price, close = price + move;
            float hi = Math.min(open, close) - 0.03f * hash(i, 7), lo = Math.max(open, close) + 0.03f * hash(7, i);
            float x = 0.1f + 0.8f * (i + 0.5f) / n;
            int c = green ? 0xFF22FF7A : 0xFFFF3B4E;
            line(x, hi, x, lo, 0.008f, c);
            rect(x - 0.03f, Math.min(open, close), x + 0.03f, Math.max(open, close), c);
            glow(x, (open + close) / 2, 0.06f, c, 0.25f);
            price = close;
        }
    }
    private void mountains(int c, float base) {
        float[] p = new float[2 * 14 + 4];
        for (int i = 0; i <= 13; i++) { p[i * 2] = i / 13f; p[i * 2 + 1] = base - 0.12f * hash(i, 90) - (i % 2) * 0.05f; }
        p[28] = 1; p[29] = 1; p[30] = 0; p[31] = 1;
        poly(p, c);
    }
    private void flower(float u, float v, float r, int c) {
        for (int i = 0; i < 5; i++) { double a = i * Math.PI * 2 / 5; disc(u + (float) Math.cos(a) * r * 0.6f, v + (float) Math.sin(a) * r * 0.6f / k(), r * 0.5f, c); }
        disc(u, v, r * 0.25f, 0xFFFFE27A);
    }
    private void biohazard(float cx, float cy, float r, int c) {
        float k = k();
        for (int i = 0; i < 3; i++) {
            double a = -Math.PI / 2 + i * Math.PI * 2 / 3;
            float x = cx + (float) Math.cos(a) * r * 0.45f, y = cy + (float) Math.sin(a) * r * 0.45f / k;
            disc(x, y, r * 0.42f, c);
            float x2 = cx + (float) Math.cos(a) * r * 0.62f, y2 = cy + (float) Math.sin(a) * r * 0.62f / k;
            disc(x2, y2, r * 0.3f, 0xFF050800);
        }
        ringp(cx, cy, r * 0.36f, r * 0.12f, c);
        disc(cx, cy, r * 0.16f, 0xFF050800);
    }
    private void snowflake(float cx, float cy, float r, int c) {
        float k = k();
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            float ex = cx + (float) Math.cos(a) * r, ey = cy + (float) Math.sin(a) * r / k;
            line(cx, cy, ex, ey, r * 0.08f, c);
            for (int j = 1; j <= 2; j++) {
                float t = j / 3f;
                float bx = cx + (float) Math.cos(a) * r * t, by = cy + (float) Math.sin(a) * r * t / k;
                for (int s = -1; s <= 1; s += 2) {
                    double b = a + s * 0.7;
                    line(bx, by, bx + (float) Math.cos(b) * r * 0.3f, by + (float) Math.sin(b) * r * 0.3f / k, r * 0.06f, c);
                }
            }
        }
    }
    private void bolt(float x1, float y1, float x2, float y2, int seg, int c) {
        float px = x1, py = y1;
        for (int i = 1; i <= seg; i++) {
            float t = i / (float) seg;
            float x = x1 + (x2 - x1) * t + (i == seg ? 0 : (hash(i, (int) (x1 * 100)) - 0.5f) * 0.2f), y = y1 + (y2 - y1) * t;
            line(px, py, x, y, 0.05f, Pen.a(c, 50));
            line(px, py, x, y, 0.022f, c);
            line(px, py, x, y, 0.008f, 0xFFFFFFFF);
            px = x; py = y;
        }
        glow(x2, y2, 0.15f, c, 0.6f);
    }
}
