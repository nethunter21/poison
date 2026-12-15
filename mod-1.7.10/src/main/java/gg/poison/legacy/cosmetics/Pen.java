package gg.poison.legacy.cosmetics;

/**
 * Version independent geometry writer for cosmetics. Works in model pixels (1/16 block, +Y down,
 * -Z = the player's front, like vanilla player models). Keeps its own matrix stack so all geometry
 * is transformed on the CPU and flushed in one batch per blend mode by the version backend.
 */
public abstract class Pen {
    private final float[] stack = new float[12 * 48];
    private int sp;
    protected final float[] m = new float[12];
    /** When true geometry goes to the additive (emissive glow) batch. */
    public boolean glow;
    /** Global alpha multiplier (fade in/out, menu preview). */
    public float alpha = 1f;

    protected Pen() { reset(); }

    public void reset() {
        for (int i = 0; i < 12; i++) m[i] = 0;
        m[0] = m[5] = m[10] = 1;
        sp = 0;
        glow = false;
    }

    // ---------------------------------------------------------------- matrices
    public void push() { System.arraycopy(m, 0, stack, sp, 12); sp += 12; }
    public void pop() { sp -= 12; System.arraycopy(stack, sp, m, 0, 12); }

    public void translate(float x, float y, float z) {
        m[3] += m[0] * x + m[1] * y + m[2] * z;
        m[7] += m[4] * x + m[5] * y + m[6] * z;
        m[11] += m[8] * x + m[9] * y + m[10] * z;
    }

    public void scale(float x, float y, float z) {
        for (int r = 0; r < 3; r++) { m[r * 4] *= x; m[r * 4 + 1] *= y; m[r * 4 + 2] *= z; }
    }
    public void scale(float s) { scale(s, s, s); }

    private void mul(float a, float b, float c, float d, float e, float f, float g, float h, float i) {
        for (int r = 0; r < 3; r++) {
            float x = m[r * 4], y = m[r * 4 + 1], z = m[r * 4 + 2];
            m[r * 4] = x * a + y * d + z * g;
            m[r * 4 + 1] = x * b + y * e + z * h;
            m[r * 4 + 2] = x * c + y * f + z * i;
        }
    }
    public void rotX(float deg) { float r = (float) Math.toRadians(deg), c = (float) Math.cos(r), s = (float) Math.sin(r); mul(1, 0, 0, 0, c, -s, 0, s, c); }
    public void rotY(float deg) { float r = (float) Math.toRadians(deg), c = (float) Math.cos(r), s = (float) Math.sin(r); mul(c, 0, s, 0, 1, 0, -s, 0, c); }
    public void rotZ(float deg) { float r = (float) Math.toRadians(deg), c = (float) Math.cos(r), s = (float) Math.sin(r); mul(c, -s, 0, s, c, 0, 0, 0, 1); }

    /** Same transform vanilla ModelPart applies: pivot (pixels) then Z, Y, X rotation (radians). */
    public void part(float px, float py, float pz, float rx, float ry, float rz) {
        translate(px, py, pz);
        if (rz != 0) rotZ((float) Math.toDegrees(rz));
        if (ry != 0) rotY((float) Math.toDegrees(ry));
        if (rx != 0) rotX((float) Math.toDegrees(rx));
    }

    // ---------------------------------------------------------------- output
    /** Receives one already transformed vertex. Every 4 calls form a quad. */
    protected abstract void vertex(float x, float y, float z, int argb, boolean additive);

    private void v(float x, float y, float z, int c) {
        vertex(m[0] * x + m[1] * y + m[2] * z + m[3], m[4] * x + m[5] * y + m[6] * z + m[7], m[8] * x + m[9] * y + m[10] * z + m[11], c, glow);
    }

    private int fade(int c) {
        if (alpha >= 1f) return c;
        return ((int) ((c >>> 24) * alpha) << 24) | (c & 0xFFFFFF);
    }

    public static int shade(int c, float f) {
        int r = Math.min(255, (int) (((c >> 16) & 255) * f)), g = Math.min(255, (int) (((c >> 8) & 255) * f)), b = Math.min(255, (int) ((c & 255) * f));
        return (c & 0xFF000000) | (r << 16) | (g << 8) | b;
    }
    public static int a(int c, int alpha) { return (Math.max(0, Math.min(255, alpha)) << 24) | (c & 0xFFFFFF); }
    public static int mix(int x, int y, float t) {
        t = Math.max(0, Math.min(1, t));
        int a = (int) ((x >>> 24) + ((y >>> 24) - (x >>> 24)) * t);
        int r = (int) (((x >> 16) & 255) + (((y >> 16) & 255) - ((x >> 16) & 255)) * t);
        int g = (int) (((x >> 8) & 255) + (((y >> 8) & 255) - ((x >> 8) & 255)) * t);
        int b = (int) ((x & 255) + ((y & 255) - (x & 255)) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
    public static int hsv(float h, float s, float v) {
        int rgb = java.awt.Color.HSBtoRGB(h, s, v);
        return 0xFF000000 | (rgb & 0xFFFFFF);
    }

    /** Flat quad, 4 corners in order. Drawn double sided by the backend (cull off). */
    public void quad(float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, int c) {
        c = fade(c);
        v(ax, ay, az, c); v(bx, by, bz, c); v(cx, cy, cz, c); v(dx, dy, dz, c);
    }
    /** Quad with a colour per corner (gradients). */
    public void quad4(float ax, float ay, float az, int ca, float bx, float by, float bz, int cb, float cx, float cy, float cz, int cc, float dx, float dy, float dz, int cd) {
        v(ax, ay, az, fade(ca)); v(bx, by, bz, fade(cb)); v(cx, cy, cz, fade(cc)); v(dx, dy, dz, fade(cd));
    }
    public void tri(float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, int c) {
        quad(ax, ay, az, bx, by, bz, cx, cy, cz, cx, cy, cz, c);
    }

    /** Axis aligned box with baked directional shading (top bright, bottom dark). */
    public void box(float x1, float y1, float z1, float x2, float y2, float z2, int c) {
        int top = glow ? c : shade(c, 1.12f), bot = glow ? c : shade(c, 0.55f), fr = glow ? c : shade(c, 0.86f), sd = glow ? c : shade(c, 0.7f);
        quad(x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, top);
        quad(x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1, bot);
        quad(x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1, fr);
        quad(x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, fr);
        quad(x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, sd);
        quad(x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2, sd);
    }
    /** Centered box. */
    public void cbox(float cx, float cy, float cz, float w, float h, float d, int c) {
        box(cx - w / 2, cy - h / 2, cz - d / 2, cx + w / 2, cy + h / 2, cz + d / 2, c);
    }

    /** Soft emissive shell: a few additive layers growing outward. */
    public void halo(float x1, float y1, float z1, float x2, float y2, float z2, int c, float grow) {
        boolean g = glow;
        glow = true;
        int base = c >>> 24;
        for (int i = 1; i <= 3; i++) {
            float e = grow * i / 3f;
            box(x1 - e, y1 - e, z1 - e, x2 + e, y2 + e, z2 + e, a(c, base / (i + 2)));
        }
        glow = g;
    }

    private static final float[] SIN = new float[65], COS = new float[65];
    static { for (int i = 0; i <= 64; i++) { SIN[i] = (float) Math.sin(i * Math.PI * 2 / 64); COS[i] = (float) Math.cos(i * Math.PI * 2 / 64); } }
    private static int step(int seg) { return Math.max(1, 64 / seg); }

    /** Flat annulus in the XZ plane at y. */
    public void ring(float y, float r1, float r2, int seg, int c) {
        int st = step(seg);
        for (int i = 0; i < 64; i += st) {
            int j = Math.min(64, i + st);
            quad(COS[i] * r1, y, SIN[i] * r1, COS[i] * r2, y, SIN[i] * r2, COS[j] * r2, y, SIN[j] * r2, COS[j] * r1, y, SIN[j] * r1, c);
        }
    }

    /** Solid torus in the XZ plane (halos, rims). R = ring radius, r = tube radius. */
    public void torus(float R, float r, int seg, int side, int c) {
        int st = step(seg), ss = step(side);
        for (int i = 0; i < 64; i += st) {
            int i2 = Math.min(64, i + st);
            for (int j = 0; j < 64; j += ss) {
                int j2 = Math.min(64, j + ss);
                float lj = 0.62f + 0.45f * Math.max(0, -SIN[j]) + 0.12f * COS[j];
                int col = glow ? c : shade(c, lj);
                quad(
                    COS[i] * (R + r * COS[j]), r * SIN[j], SIN[i] * (R + r * COS[j]),
                    COS[i2] * (R + r * COS[j]), r * SIN[j], SIN[i2] * (R + r * COS[j]),
                    COS[i2] * (R + r * COS[j2]), r * SIN[j2], SIN[i2] * (R + r * COS[j2]),
                    COS[i] * (R + r * COS[j2]), r * SIN[j2], SIN[i] * (R + r * COS[j2]), col);
            }
        }
    }

    /** Cylinder along -Y (upwards) from y=0 to y=-h. */
    public void cylinder(float r1, float r2, float h, int seg, int c, boolean caps) {
        int st = step(seg);
        for (int i = 0; i < 64; i += st) {
            int j = Math.min(64, i + st);
            float l = 0.62f + 0.3f * (float) Math.max(0, -SIN[i]) + 0.18f * COS[i];
            quad(COS[i] * r1, 0, SIN[i] * r1, COS[j] * r1, 0, SIN[j] * r1, COS[j] * r2, -h, SIN[j] * r2, COS[i] * r2, -h, SIN[i] * r2, glow ? c : shade(c, l));
            if (caps) {
                tri(0, -h, 0, COS[i] * r2, -h, SIN[i] * r2, COS[j] * r2, -h, SIN[j] * r2, glow ? c : shade(c, 1.1f));
                tri(0, 0, 0, COS[i] * r1, 0, SIN[i] * r1, COS[j] * r1, 0, SIN[j] * r1, glow ? c : shade(c, 0.5f));
            }
        }
    }
    public void cone(float r, float h, int seg, int c) { cylinder(r, 0.001f, h, seg, c, true); }

    /** Lat/long sphere. */
    public void sphere(float r, int seg, int c) {
        int st = step(seg);
        int rings = Math.max(3, seg / 2);
        for (int a = 0; a < rings; a++) {
            double t1 = Math.PI * a / rings - Math.PI / 2, t2 = Math.PI * (a + 1) / rings - Math.PI / 2;
            float y1 = (float) Math.sin(t1) * r, y2 = (float) Math.sin(t2) * r, q1 = (float) Math.cos(t1) * r, q2 = (float) Math.cos(t2) * r;
            float l = glow ? 1f : 0.55f + 0.55f * (float) (-(Math.sin(t1) + Math.sin(t2)) / 2) * 0.8f + 0.25f;
            for (int i = 0; i < 64; i += st) {
                int j = Math.min(64, i + st);
                float side = glow ? 1f : 0.9f + 0.1f * COS[i];
                quad(COS[i] * q1, y1, SIN[i] * q1, COS[j] * q1, y1, SIN[j] * q1, COS[j] * q2, y2, SIN[j] * q2, COS[i] * q2, y2, SIN[i] * q2, glow ? c : shade(c, l * side));
            }
        }
    }

    /** Diamond / gem (octahedron). */
    public void gem(float r, float h, int c) {
        int[] cols = glow ? new int[] { c, c, c, c } : new int[] { shade(c, 1.15f), shade(c, 0.85f), shade(c, 0.7f), shade(c, 0.95f) };
        float[] xs = { r, 0, -r, 0, r }, zs = { 0, r, 0, -r, 0 };
        for (int i = 0; i < 4; i++) {
            tri(0, -h, 0, xs[i], 0, zs[i], xs[i + 1], 0, zs[i + 1], cols[i]);
            tri(0, h, 0, xs[i], 0, zs[i], xs[i + 1], 0, zs[i + 1], shade(cols[i], 0.7f));
        }
    }


    /** Square rod between two points (bones, swords, beams). */
    public void rod(float x1, float y1, float z1, float x2, float y2, float z2, float w, int c) { rod(x1, y1, z1, x2, y2, z2, w, w, c); }
    public void rod(float x1, float y1, float z1, float x2, float y2, float z2, float w1, float w2, int c) {
        float dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-4f) return;
        dx /= len; dy /= len; dz /= len;
        // any vector not parallel to d
        float ax = Math.abs(dy) < 0.9f ? 0 : 1, ay = Math.abs(dy) < 0.9f ? 1 : 0, az = 0;
        float ux = dy * az - dz * ay, uy = dz * ax - dx * az, uz = dx * ay - dy * ax;
        float ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz); ux /= ul; uy /= ul; uz /= ul;
        float vx = dy * uz - dz * uy, vy = dz * ux - dx * uz, vz = dx * uy - dy * ux;
        float h1 = w1 / 2, h2 = w2 / 2;
        float[][] corners = { { 1, 1 }, { -1, 1 }, { -1, -1 }, { 1, -1 } };
        float[] shades = { 1.1f, 0.85f, 0.6f, 0.8f };
        for (int i = 0; i < 4; i++) {
            float[] a = corners[i], b = corners[(i + 1) % 4];
            int col = glow ? c : shade(c, shades[i]);
            quad(x1 + (ux * a[0] + vx * a[1]) * h1, y1 + (uy * a[0] + vy * a[1]) * h1, z1 + (uz * a[0] + vz * a[1]) * h1,
                 x1 + (ux * b[0] + vx * b[1]) * h1, y1 + (uy * b[0] + vy * b[1]) * h1, z1 + (uz * b[0] + vz * b[1]) * h1,
                 x2 + (ux * b[0] + vx * b[1]) * h2, y2 + (uy * b[0] + vy * b[1]) * h2, z2 + (uz * b[0] + vz * b[1]) * h2,
                 x2 + (ux * a[0] + vx * a[1]) * h2, y2 + (uy * a[0] + vy * a[1]) * h2, z2 + (uz * a[0] + vz * a[1]) * h2, col);
        }
    }

    /** Flat fan of triangles in the local XY plane (wing membranes, petals): centre colour to edge colour. */
    public void fan(float cx, float cy, float[] pts, int cc, int ce) {
        int n = pts.length / 2;
        for (int i = 0; i + 1 < n; i++)
            quad4(cx, cy, 0, cc, pts[i * 2], pts[i * 2 + 1], 0, ce, pts[i * 2 + 2], pts[i * 2 + 3], 0, ce, cx, cy, 0, cc);
    }

    /** Flat billboard-ish glow disc facing +Z/-Z (both sides). Gradient centre -> edge. */
    public void flare(float r, int c) {
        boolean g = glow;
        glow = true;
        int edge = c & 0xFFFFFF;
        for (int i = 0; i < 64; i += 4) {
            int j = i + 4;
            quad4(0, 0, 0, c, COS[i] * r, SIN[i] * r, 0, edge, COS[j] * r, SIN[j] * r, 0, edge, 0, 0, 0, c);
        }
        glow = g;
    }
}
