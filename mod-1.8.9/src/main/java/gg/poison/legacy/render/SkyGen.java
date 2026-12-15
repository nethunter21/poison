package gg.poison.legacy.render;

import java.util.Random;

/**
 * Procedural equirectangular skies (pure Java, no game classes; shared by every client version).
 * Generated once per style in the background, then drawn as one textured dome: zero per-frame cost.
 * Row 0 = straight up, last row = straight down; the horizon is the middle row.
 */
public final class SkyGen {
    public static final int W = 1024, H = 512;

    /** Horizon colour of a style, used to tint the fog so the world blends into the sky. */
    public static int horizon(String style) {
        if (style.equals("nebula")) return 0x2A1F4D;
        if (style.equals("sunset")) return 0xF08A5D;
        if (style.equals("synthwave")) return 0x7A2A8C;
        if (style.equals("deep")) return 0x0D1020;
        if (style.equals("matrix")) return 0x06301A;
        if (style.equals("galaxy")) return 0x1A1240;
        if (style.equals("bloodmoon")) return 0x4A0A10;
        if (style.equals("daylight")) return 0xBFDDF5;
        if (style.equals("dawn")) return 0xF7C6B8;
        if (style.equals("candy")) return 0xF5A8D8;
        if (style.equals("void")) return 0x020204;
        if (style.equals("storm")) return 0x2A3038;
        if (style.equals("frost")) return 0x7FC8E0;
        return 0x0E3B44; // aurora
    }

    public static int[] generate(String style, int accent, boolean withStars) {
        int[] px = new int[W * H];
        Random rng = new Random(style.hashCode() * 31L + 7);
        long seed = style.hashCode();
        for (int y = 0; y < H; y++) {
            double v = y / (double) (H - 1);      // 0 up .. 1 down
            double alt = 1 - v * 2;               // +1 zenith .. -1 nadir
            for (int x = 0; x < W; x++) {
                double u = x / (double) W;
                double lon = u * Math.PI * 2;
                // 3D direction for seamless noise around the sphere
                double cl = Math.cos(Math.asin(Math.max(-1, Math.min(1, alt))));
                double dx = Math.cos(lon) * cl, dz = Math.sin(lon) * cl, dy = alt;
                px[y * W + x] = shade(style, accent, dx, dy, dz, alt, u, seed);
            }
        }
        // stars: crisp points with a tiny halo, more toward the zenith
        int stars = !withStars ? 0 : style.equals("sunset") || style.equals("dawn") || style.equals("candy") ? 400 : style.equals("matrix") || style.equals("daylight") || style.equals("storm") ? 0 : style.equals("void") || style.equals("galaxy") ? 5200 : 2600;
        for (int i = 0; i < stars; i++) {
            int x = rng.nextInt(W);
            int y = (int) (Math.pow(rng.nextDouble(), 1.35) * H * 0.52);
            double b = 0.35 + rng.nextDouble() * 0.65;
            if (rng.nextInt(18) == 0) b = 1.3;
            int tint = rng.nextInt(5) == 0 ? 0xFFD9B0 : rng.nextInt(4) == 0 ? 0xBFD8FF : 0xFFFFFF;
            add(px, x, y, tint, b);
            if (b > 0.9) { add(px, x + 1, y, tint, b * 0.35); add(px, x - 1, y, tint, b * 0.35); add(px, x, y + 1, tint, b * 0.35); add(px, x, y - 1, tint, b * 0.35); }
        }
        if (style.equals("matrix")) rain(px, rng);
        if (style.equals("storm")) bolts(px, rng);
        return px;
    }

    private static int shade(String style, int accent, double dx, double dy, double dz, double alt, double u, long seed) {
        double up = Math.max(0, alt), down = Math.max(0, -alt);
        double[] c;
        if (style.equals("nebula")) {
            c = mix(rgb(0x2A1F4D), rgb(0x05030C), Math.pow(up, 0.6));
            double n = fbm(dx * 2.2, dy * 2.2, dz * 2.2, seed, 6);
            double n2 = fbm(dx * 4 + 9, dy * 4, dz * 4 - 3, seed + 3, 5);
            double cloud = smooth(0.48, 0.8, n) * (1 - down);
            c = addc(c, mix(rgb(0xFF3FA4), rgb(0x3FD0FF), n2), cloud * 0.55);
            c = addc(c, rgb(0x8A5CFF), smooth(0.6, 0.9, n2) * 0.35 * (1 - down));
        } else if (style.equals("sunset")) {
            c = mix(rgb(0xF08A5D), rgb(0x3A2B6B), Math.pow(up, 0.55));
            c = mix(c, rgb(0x2B1B3A), Math.min(1, down * 3));
            double glow = Math.pow(Math.max(0, dx), 18) * Math.exp(-Math.abs(alt - 0.05) * 9);
            c = addc(c, rgb(0xFFD08A), glow * 1.4);
            double clouds = smooth(0.55, 0.75, fbm(dx * 3, dy * 9, dz * 3, seed, 5)) * Math.exp(-Math.abs(alt - 0.15) * 6);
            c = mix(c, mix(rgb(0xFF9E7A), rgb(0x8C4A7A), Math.min(1, up * 3)), clouds * 0.6);
        } else if (style.equals("synthwave")) {
            c = mix(rgb(0xFF5FA2), rgb(0x1A0B33), Math.pow(up, 0.5));
            c = mix(c, rgb(0x12062A), Math.min(1, down * 2.5));
            // striped sun
            double sx = Math.atan2(dz, dx), sd = Math.hypot(sx, (alt - 0.16) * 3.2);
            if (sd < 0.42) {
                double band = alt < 0.16 && ((int) ((0.16 - alt) * 90)) % 3 == 0 ? 0 : 1;
                c = mix(c, mix(rgb(0xFFE36A), rgb(0xFF2E88), Math.max(0, Math.min(1, (0.58 - alt) * 1.6))), band);
            } else c = addc(c, rgb(0xFF2E88), Math.exp(-(sd - 0.42) * 6) * 0.45);
            // grid below the horizon
            if (alt < -0.01) {
                double depth = 1 / Math.max(0.02, -alt);
                double gx = Math.abs(((u * 40) % 1) - 0.5), gz = Math.abs(((depth * 0.6) % 1) - 0.5);
                double line = Math.max(smooth(0.46, 0.5, gx), smooth(0.44, 0.5, gz)) * Math.min(1, -alt * 10);
                c = addc(c, rgb(0xC43CFF), line * 0.9);
            }
        } else if (style.equals("deep")) {
            c = mix(rgb(0x0D1020), rgb(0x020208), Math.pow(up, 0.5));
            // milky way band
            double band = Math.exp(-Math.pow((dy * 0.8 + dx * 0.6) * 3.2, 2));
            double n = fbm(dx * 5, dy * 5, dz * 5, seed, 6);
            c = addc(c, rgb(0x9FB4FF), band * smooth(0.35, 0.85, n) * 0.45);
            c = addc(c, rgb(0xFFC9A6), band * smooth(0.6, 0.95, n) * 0.25);
        } else if (style.equals("matrix")) {
            c = mix(rgb(0x06301A), rgb(0x010805), Math.pow(up, 0.5));
        } else if (style.equals("galaxy")) {
            c = mix(rgb(0x1A1240), rgb(0x03020A), Math.pow(up, 0.5));
            // tilted spiral disc with a bright core
            double bx = dx * 0.9 + dy * 0.43, by = dy * 0.9 - dx * 0.43;
            double r = Math.hypot(bx, dz), ang = Math.atan2(dz, bx);
            double arms = 0.5 + 0.5 * Math.cos(ang * 2 - r * 9);
            double disc = Math.exp(-Math.pow(by * 6, 2)) * Math.exp(-r * 1.2);
            double n = fbm(dx * 6, dy * 6, dz * 6, seed, 6);
            c = addc(c, mix(rgb(0x6A7CFF), rgb(0xFF7AD9), n), disc * (0.35 + arms) * smooth(0.25, 0.75, n) * 2.2);
            c = addc(c, rgb(0x8F7CFF), Math.exp(-Math.pow(by * 4, 2)) * 0.22 * (1 - down));
            c = addc(c, rgb(0xFFE2B8), Math.exp(-Math.pow(r * 2.5, 2)) * Math.exp(-Math.pow(by * 7, 2)) * 1.8);
            c = addc(c, rgb(0x3FD0FF), smooth(0.62, 0.9, fbm(dx * 3 + 4, dy * 3, dz * 3, seed + 9, 5)) * 0.25 * (1 - down));
        } else if (style.equals("bloodmoon")) {
            c = mix(rgb(0x4A0A10), rgb(0x0A0204), Math.pow(up, 0.5));
            c = mix(c, rgb(0x120306), Math.min(1, down * 3));
            double md = Math.hypot((Math.atan2(dz, dx) - 0.6) * 0.55, (alt - 0.42) * 1.15);
            if (md < 0.13) {
                double crater = fbm(dx * 30, dy * 30, dz * 30, seed + 5, 4);
                c = mix(c, mix(rgb(0xFF5A3C), rgb(0x9A1A14), crater), 1);
            } else c = addc(c, rgb(0xFF2A1A), Math.exp(-(md - 0.13) * 9) * 0.6);
            double cl = smooth(0.55, 0.8, fbm(dx * 3, dy * 7, dz * 3, seed, 5)) * Math.exp(-Math.abs(alt - 0.2) * 4);
            c = mix(c, rgb(0x1A0508), cl * 0.7);
        } else if (style.equals("daylight")) {
            c = mix(rgb(0xBFDDF5), rgb(0x3C7FD8), Math.pow(up, 0.6));
            c = mix(c, rgb(0x8FA8B8), Math.min(1, down * 3));
            double sun = Math.hypot(Math.atan2(dz, dx) + 1.2, (alt - 0.55));
            c = addc(c, rgb(0xFFF6D8), Math.exp(-sun * 22) * 1.6 + Math.exp(-sun * 4) * 0.25);
            double cl = smooth(0.5, 0.72, fbm(dx * 2.5 / (up + 0.25), dy, dz * 2.5 / (up + 0.25), seed, 6)) * smooth(0.02, 0.2, alt);
            c = mix(c, mix(rgb(0xFFFFFF), rgb(0xC9D6E3), fbm(dx * 9, dy * 9, dz * 9, seed + 2, 3)), cl * 0.9);
        } else if (style.equals("dawn")) {
            c = mix(rgb(0xF7C6B8), rgb(0x6B7FC8), Math.pow(up, 0.5));
            c = mix(c, rgb(0x4A3A5A), Math.min(1, down * 3));
            c = addc(c, rgb(0xFFE0A0), Math.pow(Math.max(0, -dx), 12) * Math.exp(-Math.abs(alt) * 10) * 1.2);
            double cl = smooth(0.55, 0.78, fbm(dx * 3, dy * 10, dz * 3, seed, 5)) * Math.exp(-Math.abs(alt - 0.12) * 5);
            c = mix(c, rgb(0xFFB8C8), cl * 0.55);
        } else if (style.equals("candy")) {
            c = mix(rgb(0xF5A8D8), rgb(0x8AB8FF), Math.pow(up, 0.6));
            c = mix(c, rgb(0xC890E0), Math.min(1, down * 3));
            double cl = smooth(0.45, 0.7, fbm(dx * 2.2 / (up + 0.3), dy, dz * 2.2 / (up + 0.3), seed, 5)) * smooth(0.0, 0.15, alt);
            c = mix(c, mix(rgb(0xFFFFFF), rgb(0xFFD0EC), fbm(dx * 7, dy * 7, dz * 7, seed + 4, 3)), cl * 0.85);
        } else if (style.equals("void")) {
            c = mix(rgb(0x020204), rgb(0x000000), up);
            c = addc(c, rgb(accent), Math.exp(-Math.abs(alt) * 18) * 0.25);
        } else if (style.equals("storm")) {
            c = mix(rgb(0x2A3038), rgb(0x0E1116), Math.pow(up, 0.5));
            double n = fbm(dx * 2.5, dy * 4, dz * 2.5, seed, 7);
            c = mix(c, mix(rgb(0x3A424C), rgb(0x0A0C10), n), smooth(0.3, 0.7, n) * (1 - down));
        } else if (style.equals("frost")) {
            c = mix(rgb(0x7FC8E0), rgb(0x0A1A3A), Math.pow(up, 0.55));
            c = mix(c, rgb(0x1A2A40), Math.min(1, down * 3));
            for (int k = 0; k < 2; k++) {
                double wave = Math.sin(dz * 4 + k * 2) * 0.12 + 0.45 + k * 0.12;
                double curtain = Math.exp(-Math.pow((alt - wave) * 8, 2)) * (0.5 + 0.5 * fbm(dx * 16, dy * 2, dz * 16, seed + k, 4));
                c = addc(c, k == 0 ? rgb(0x9FFFF0) : rgb(0xFF9FE0), curtain * 0.55 * smooth(0, 0.25, alt));
            }
        } else { // aurora
            c = mix(rgb(0x0E3B44), rgb(0x040A14), Math.pow(up, 0.55));
            c = mix(c, rgb(0x061418), Math.min(1, down * 3));
            double[] ac = rgb(accent);
            for (int k = 0; k < 3; k++) {
                double off = k * 1.7;
                double wave = Math.sin(dx * 3 + off) * 0.18 + Math.sin(dz * 5 - off) * 0.08 + 0.32 + k * 0.1;
                double curtain = Math.exp(-Math.pow((alt - wave) * 7, 2));
                double rays = 0.55 + 0.45 * fbm(dx * 14 + off, dy * 2, dz * 14, seed + k, 4);
                double fade = smooth(0.0, 0.25, alt);
                double[] col = k == 1 ? mix(ac, rgb(0x7A5CFF), 0.5) : ac;
                c = addc(c, col, curtain * rays * fade * (k == 1 ? 0.45 : 0.7));
            }
        }
        return 0xFF000000 | pack(c);
    }

    private static void rain(int[] px, Random rng) {
        for (int col = 0; col < W; col += 6) {
            if (rng.nextInt(3) != 0) continue;
            int start = rng.nextInt(H / 2), len = 30 + rng.nextInt(120);
            for (int i = 0; i < len; i++) {
                int y = start + i;
                if (y >= H) break;
                double b = (i / (double) len) * (((y / 4) % 2 == 0) ? 1 : 0.6);
                for (int k = 0; k < 2; k++) add(px, col + k, y, 0x3DFF7A, b * 0.8);
            }
        }
    }

    private static void bolts(int[] px, Random rng) {
        for (int b = 0; b < 3; b++) {
            double x = rng.nextInt(W), y = H * 0.08;
            while (y < H * 0.5) {
                double nx = x + (rng.nextDouble() - 0.5) * 14, ny = y + 3 + rng.nextDouble() * 5;
                for (int i = 0; i < 8; i++) {
                    double t = i / 8.0;
                    int ix = (int) (x + (nx - x) * t), iy = (int) (y + (ny - y) * t);
                    add(px, ix, iy, 0xD8E8FF, 1.0);
                    add(px, ix + 1, iy, 0x8FB0FF, 0.5); add(px, ix - 1, iy, 0x8FB0FF, 0.5);
                }
                x = nx; y = ny;
            }
        }
    }

    // ------------------------------------------------------------------ colour + noise helpers
    private static double[] rgb(int c) { return new double[] { ((c >> 16) & 255) / 255.0, ((c >> 8) & 255) / 255.0, (c & 255) / 255.0 }; }
    private static double[] mix(double[] a, double[] b, double t) {
        t = Math.max(0, Math.min(1, t));
        return new double[] { a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t };
    }
    private static double[] addc(double[] a, double[] b, double k) { return new double[] { a[0] + b[0] * k, a[1] + b[1] * k, a[2] + b[2] * k }; }
    private static int pack(double[] c) {
        int r = (int) Math.round(Math.max(0, Math.min(1, c[0])) * 255), g = (int) Math.round(Math.max(0, Math.min(1, c[1])) * 255), b = (int) Math.round(Math.max(0, Math.min(1, c[2])) * 255);
        return (r << 16) | (g << 8) | b;
    }
    private static void add(int[] px, int x, int y, int tint, double k) {
        if (y < 0 || y >= H) return;
        x = ((x % W) + W) % W;
        int p = px[y * W + x];
        int r = Math.min(255, ((p >> 16) & 255) + (int) (((tint >> 16) & 255) * k));
        int g = Math.min(255, ((p >> 8) & 255) + (int) (((tint >> 8) & 255) * k));
        int b = Math.min(255, (p & 255) + (int) ((tint & 255) * k));
        px[y * W + x] = 0xFF000000 | (r << 16) | (g << 8) | b;
    }
    private static double smooth(double a, double b, double x) { double t = Math.max(0, Math.min(1, (x - a) / (b - a))); return t * t * (3 - 2 * t); }

    private static double hash(int x, int y, int z, long seed) {
        long h = seed * 0x9E3779B97F4A7C15L + x * 0x632BE59BD9B4E019L + y * 0x85157AF5L + z * 0x1B873593L;
        h ^= h >>> 29; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 32;
        return (h & 0xFFFFFFL) / (double) 0xFFFFFF;
    }
    private static double noise(double x, double y, double z, long seed) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y), zi = (int) Math.floor(z);
        double xf = x - xi, yf = y - yi, zf = z - zi;
        double u = xf * xf * (3 - 2 * xf), v = yf * yf * (3 - 2 * yf), w = zf * zf * (3 - 2 * zf);
        double x00 = lerp(hash(xi, yi, zi, seed), hash(xi + 1, yi, zi, seed), u);
        double x10 = lerp(hash(xi, yi + 1, zi, seed), hash(xi + 1, yi + 1, zi, seed), u);
        double x01 = lerp(hash(xi, yi, zi + 1, seed), hash(xi + 1, yi, zi + 1, seed), u);
        double x11 = lerp(hash(xi, yi + 1, zi + 1, seed), hash(xi + 1, yi + 1, zi + 1, seed), u);
        return lerp(lerp(x00, x10, v), lerp(x01, x11, v), w);
    }
    private static double lerp(double a, double b, double t) { return a + (b - a) * t; }
    private static double fbm(double x, double y, double z, long seed, int oct) {
        double sum = 0, amp = 0.5, f = 1, norm = 0;
        for (int i = 0; i < oct; i++) { sum += noise(x * f, y * f, z * f, seed + i) * amp; norm += amp; amp *= 0.5; f *= 2.03; }
        return sum / norm;
    }

    private SkyGen() {}
}
