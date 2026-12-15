package gg.poison.legacy.gui;

import gg.poison.legacy.cosmetics.CapeArt;
import gg.poison.legacy.cosmetics.Catalog;
import gg.poison.legacy.cosmetics.Cosmetics;
import gg.poison.legacy.cosmetics.Pen;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Locker thumbnails. Rendered off-thread with a tiny software rasteriser (pure Java), uploaded on
 * the render thread one per frame, then cached for the session. Costs nothing once generated.
 */
public final class Thumbs {
    public static final int SIZE = 96;
    private static final Map<String, int[]> READY = new ConcurrentHashMap<String, int[]>();
    private static final Map<String, Integer> TEX = new HashMap<String, Integer>();
    private static final Map<String, Boolean> QUEUED = new ConcurrentHashMap<String, Boolean>();
    private static ExecutorService pool;

    /** Texture handle for this item, or -1 while it is still being drawn. */
    public static int get(Ui ui, Catalog.Item it, int accent, int accent2) {
        Integer t = TEX.get(it.id);
        if (t != null) return t;
        int[] px = READY.remove(it.id);
        if (px != null) { int h = ui.texture(px, SIZE, SIZE); TEX.put(it.id, h); return h; }
        if (QUEUED.putIfAbsent(it.id, Boolean.TRUE) == null) {
            if (pool == null) pool = Executors.newSingleThreadExecutor(r -> { Thread th = new Thread(r, "xx-thumbs"); th.setDaemon(true); th.setPriority(Thread.MIN_PRIORITY); return th; });
            final Catalog.Item item = it;
            pool.submit(() -> { try { READY.put(item.id, item.slot == Catalog.Slot.CAPE ? cape(item.id) : model(item, accent, accent2)); } catch (Throwable ignored) { } });
        }
        return -1;
    }

    private static int[] cape(String id) {
        int[] src = CapeArt.make(id);
        int[] out = new int[SIZE * SIZE];
        int h = SIZE - 8, w = h * 10 / 16, ox = (SIZE - w) / 2, oy = 4;
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            // box filter from the HD face
            int sx0 = CapeArt.FX + x * CapeArt.FW / w, sx1 = CapeArt.FX + (x + 1) * CapeArt.FW / w;
            int sy0 = CapeArt.FY + y * CapeArt.FH / h, sy1 = CapeArt.FY + (y + 1) * CapeArt.FH / h;
            int r = 0, g = 0, b = 0, n = 0;
            for (int yy = sy0; yy < sy1; yy++) for (int xx = sx0; xx < sx1; xx++) { int c = src[yy * CapeArt.W + xx]; r += (c >> 16) & 255; g += (c >> 8) & 255; b += c & 255; n++; }
            if (n > 0) out[(oy + y) * SIZE + ox + x] = 0xFF000000 | ((r / n) << 16) | ((g / n) << 8) | (b / n);
        }
        return out;
    }

    // ------------------------------------------------------------------ software raster for 3D items
    private static final class Soft extends Pen {
        float[] v = new float[4096 * 4]; int n; boolean[] add = new boolean[4096]; int q;
        @Override protected void vertex(float x, float y, float z, int argb, boolean additive) {
            if (n + 4 > v.length) { v = java.util.Arrays.copyOf(v, v.length * 2); add = java.util.Arrays.copyOf(add, add.length * 2); }
            if ((n / 4) % 4 == 0) { if (q >= add.length) add = java.util.Arrays.copyOf(add, add.length * 2); add[q++] = additive; }
            v[n++] = x; v[n++] = y; v[n++] = z; v[n++] = Float.intBitsToFloat(argb);
        }
    }

    private static int[] model(Catalog.Item it, int a1, int a2) {
        Soft s = new Soft();
        int sk = 0xFF3A3548, sh = 0xFF2E2A3A, lg = 0xFF26222F;
        s.box(-4, -8, -4, 4, 0, 4, sk); s.box(-4, 0, -2, 4, 12, 2, sh);
        s.box(-8, 0, -2, -4, 12, 2, sk); s.box(4, 0, -2, 8, 12, 2, sk);
        s.box(-4, 12, -2, 0, 24, 2, lg); s.box(0, 12, -2, 4, 24, 2, lg);
        Cosmetics.Rig r = new Cosmetics.Rig();
        r.t = 1.3f; r.beat = 0.5f; r.accent = a1; r.accent2 = a2;
        String[] sel = { "none", "none", "none", "none", "none", "none", "none" };
        sel[it.slot.ordinal() - 1] = it.id;
        Cosmetics.render(s, r, sel[0], sel[1], sel[2], sel[3], sel[4], sel[5], sel[6]);
        float yaw = 25, cx = 0, cy = 4, zoom = SIZE / 64f;
        switch (it.slot) {
            case WINGS: yaw = 200; zoom = SIZE / 62f; cy = 2; break;
            case BACK: yaw = 200; zoom = SIZE / 40f; cy = 6; break;
            case HAT: case FACE: case HALO: cy = -6; zoom = SIZE / 30f; break;
            case PET: cx = -12; cy = -6; zoom = SIZE / 22f; yaw = 35; break;
            default: break;
        }
        if (it.id.equals("lasereyes")) { zoom = SIZE / 50f; yaw = 60; }
        return raster(s, SIZE, yaw, -12, cx, cy, zoom);
    }

    private static int[] raster(Soft s, int size, float yaw, float pitch, float cx, float cy, float zoom) {
        int SS = 2, W = size * SS, nq = s.n / 16;
        float[] zb = new float[W * W]; java.util.Arrays.fill(zb, Float.MAX_VALUE);
        float[] R = new float[W * W], G = new float[W * W], B = new float[W * W], A = new float[W * W];
        double cyw = Math.cos(Math.toRadians(yaw)), syw = Math.sin(Math.toRadians(yaw)), cp = Math.cos(Math.toRadians(pitch)), sp = Math.sin(Math.toRadians(pitch));
        float[] p = new float[s.n];
        float[] depth = new float[nq];
        for (int i = 0; i < s.n; i += 4) {
            float x = s.v[i] - cx, y = s.v[i + 1] - cy, z = s.v[i + 2];
            float x2 = (float) (x * cyw + z * syw), z2 = (float) (-x * syw + z * cyw);
            float y2 = (float) (y * cp - z2 * sp), z3 = (float) (y * sp + z2 * cp);
            float persp = 1f / (1f + z3 * 0.006f);
            p[i] = W / 2f + x2 * zoom * SS * persp; p[i + 1] = W / 2f + y2 * zoom * SS * persp; p[i + 2] = z3; p[i + 3] = s.v[i + 3];
            depth[i / 16] += z3 / 4;
        }
        Integer[] order = new Integer[nq];
        for (int i = 0; i < nq; i++) order[i] = i;
        // opaque first (z-buffer), then translucent / additive back to front
        java.util.List<Integer> tr = new java.util.ArrayList<Integer>();
        for (int qi = 0; qi < nq; qi++) {
            boolean opaque = !s.add[qi];
            for (int k = 0; k < 4; k++) if ((Float.floatToRawIntBits(p[qi * 16 + k * 4 + 3]) >>> 24) < 250) opaque = false;
            if (opaque) { tri(p, qi * 16, 0, 1, 2, zb, R, G, B, A, W, 0); tri(p, qi * 16, 0, 2, 3, zb, R, G, B, A, W, 0); }
            else tr.add(qi);
        }
        final float[] dd = depth;
        java.util.Collections.sort(tr, (a, b) -> Float.compare(dd[b], dd[a]));
        for (int qi : tr) { int m = s.add[qi] ? 2 : 1; tri(p, qi * 16, 0, 1, 2, zb, R, G, B, A, W, m); tri(p, qi * 16, 0, 2, 3, zb, R, G, B, A, W, m); }
        int[] out = new int[size * size];
        for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
            float r = 0, g = 0, b = 0, a = 0;
            for (int j = 0; j < SS; j++) for (int i = 0; i < SS; i++) { int k = (y * SS + j) * W + x * SS + i; r += R[k]; g += G[k]; b += B[k]; a += A[k]; }
            float d = SS * SS;
            a /= d;
            if (a <= 0.001f) continue;
            // stored premultiplied, un-premultiply for the texture
            out[y * size + x] = (cl(a) << 24) | (cl(r / d / a) << 16) | (cl(g / d / a) << 8) | cl(b / d / a);
        }
        return out;
    }
    private static int cl(float v) { return Math.max(0, Math.min(255, (int) (v * 255))); }

    private static void tri(float[] p, int o, int a, int b, int c, float[] zb, float[] R, float[] G, float[] B, float[] A, int W, int mode) {
        float x0 = p[o + a * 4], y0 = p[o + a * 4 + 1], z0 = p[o + a * 4 + 2], x1 = p[o + b * 4], y1 = p[o + b * 4 + 1], z1 = p[o + b * 4 + 2], x2 = p[o + c * 4], y2 = p[o + c * 4 + 1], z2 = p[o + c * 4 + 2];
        float area = (x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0);
        if (Math.abs(area) < 1e-6) return;
        int ca = Float.floatToRawIntBits(p[o + a * 4 + 3]), cb = Float.floatToRawIntBits(p[o + b * 4 + 3]), cc = Float.floatToRawIntBits(p[o + c * 4 + 3]);
        int minx = Math.max(0, (int) Math.floor(Math.min(x0, Math.min(x1, x2)))), maxx = Math.min(W - 1, (int) Math.ceil(Math.max(x0, Math.max(x1, x2))));
        int miny = Math.max(0, (int) Math.floor(Math.min(y0, Math.min(y1, y2)))), maxy = Math.min(W - 1, (int) Math.ceil(Math.max(y0, Math.max(y1, y2))));
        for (int y = miny; y <= maxy; y++) for (int x = minx; x <= maxx; x++) {
            float px = x + .5f, py = y + .5f;
            float w0 = ((x1 - px) * (y2 - py) - (x2 - px) * (y1 - py)) / area, w1 = ((x2 - px) * (y0 - py) - (x0 - px) * (y2 - py)) / area, w2 = 1 - w0 - w1;
            if (w0 < 0 || w1 < 0 || w2 < 0) continue;
            float z = w0 * z0 + w1 * z1 + w2 * z2;
            int k = y * W + x;
            if (z > zb[k]) continue;
            float al = (w0 * (ca >>> 24) + w1 * (cb >>> 24) + w2 * (cc >>> 24)) / 255f;
            float cr = (w0 * ((ca >> 16) & 255) + w1 * ((cb >> 16) & 255) + w2 * ((cc >> 16) & 255)) / 255f;
            float cg = (w0 * ((ca >> 8) & 255) + w1 * ((cb >> 8) & 255) + w2 * ((cc >> 8) & 255)) / 255f;
            float cbl = (w0 * (ca & 255) + w1 * (cb & 255) + w2 * (cc & 255)) / 255f;
            // premultiplied accumulation over a transparent background
            if (mode == 0) { zb[k] = z; R[k] = cr; G[k] = cg; B[k] = cbl; A[k] = 1; }
            else if (mode == 1) { R[k] = R[k] * (1 - al) + cr * al; G[k] = G[k] * (1 - al) + cg * al; B[k] = B[k] * (1 - al) + cbl * al; A[k] = A[k] * (1 - al) + al; }
            else { R[k] = Math.min(1, R[k] + cr * al); G[k] = Math.min(1, G[k] + cg * al); B[k] = Math.min(1, B[k] + cbl * al); A[k] = Math.min(1, A[k] + al * 0.8f); }
        }
    }

    private Thumbs() {}
}
