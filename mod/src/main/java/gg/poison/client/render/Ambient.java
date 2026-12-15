package gg.poison.client.render;

import gg.poison.client.module.Modules;
import gg.poison.client.util.Colors;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;

import java.util.Random;

/**
 * Ambient world particles drifting around you (fireflies, snow, petals, embers, coins, orbs).
 * A fixed pool of plain arrays, recycled in place: no allocation per frame, two draw batches.
 */
public final class Ambient {
    private static final int MAX = 360;
    private static final Random RNG = new Random();
    private static final double[] X = new double[MAX], Y = new double[MAX], Z = new double[MAX], VX = new double[MAX], VY = new double[MAX], VZ = new double[MAX];
    private static final float[] AGE = new float[MAX], LIFE = new float[MAX], PH = new float[MAX], SZ = new float[MAX];
    private static final int[] COL = new int[MAX];
    private static String style = "";
    private static int count;
    private static final double R = 14;

    private static VertexConsumer vc; private static Matrix4f mat; private static float rx, ry, rz, ux, uy, uz;
    private static void quad(double x, double y, double z, double s, int col) {
        float ax = (float) ((rx + ux) * s), ay = (float) ((ry + uy) * s), az = (float) ((rz + uz) * s);
        float bx = (float) ((rx - ux) * s), by = (float) ((ry - uy) * s), bz = (float) ((rz - uz) * s);
        vc.vertex(mat, (float) x - ax, (float) y - ay, (float) z - az).texture(0, 0).color(col);
        vc.vertex(mat, (float) x - bx, (float) y - by, (float) z - bz).texture(0, 1).color(col);
        vc.vertex(mat, (float) x + ax, (float) y + ay, (float) z + az).texture(1, 1).color(col);
        vc.vertex(mat, (float) x + bx, (float) y + by, (float) z + bz).texture(1, 0).color(col);
    }
    private static void stretched(double x, double y, double z, double dx, double dy, double dz, double w, int col) {
        double fx = ry * uz - rz * uy, fy = rz * ux - rx * uz, fz = rx * uy - ry * ux;
        double cx = dy * fz - dz * fy, cy = dz * fx - dx * fz, cz = dx * fy - dy * fx;
        double len = Math.sqrt(cx * cx + cy * cy + cz * cz);
        if (len < 1e-6) { cx = ux; cy = uy; cz = uz; len = 1; }
        cx = cx / len * w; cy = cy / len * w; cz = cz / len * w;
        vc.vertex(mat, (float) (x - dx), (float) (y - dy), (float) (z - dz)).texture(0, 0.5f).color(col);
        vc.vertex(mat, (float) (x + cx), (float) (y + cy), (float) (z + cz)).texture(0.5f, 0).color(col);
        vc.vertex(mat, (float) (x + dx), (float) (y + dy), (float) (z + dz)).texture(1, 0.5f).color(col);
        vc.vertex(mat, (float) (x - cx), (float) (y - cy), (float) (z - cz)).texture(0.5f, 1).color(col);
    }

    public static void render(MinecraftClient mc, Matrix4f m, org.joml.Quaternionf rot, VertexConsumerProvider vcp, double cx, double cy, double cz, float dt) {
        mat = m;
        Vector3f r = new Vector3f(1, 0, 0).rotate(rot), u = new Vector3f(0, 1, 0).rotate(rot);
        rx = r.x; ry = r.y; rz = r.z; ux = u.x; uy = u.y; uz = u.z;
        FxTextures.ensure();
        if (!Modules.PARTICLES.on() || mc.world == null || mc.player == null) { count = 0; return; }
        String st = Modules.PARTICLE_STYLE.get();
        int want = Math.min(MAX, (int) (90 * Modules.PARTICLE_DENSITY.get() * Modules.q()));
        Entity p = mc.player;
        double PX = p.getX(), PY = p.getY(), PZ = p.getZ();
        if (!st.equals(style)) { style = st; count = 0; }
        while (count < want) spawn(count++, st, PX, PY, PZ, true);
        if (count > want) count = want;
        float s60 = dt * 60, t = System.currentTimeMillis() / 1000f;
        for (int i = 0; i < count; i++) {
            AGE[i] += dt;
            double dx = X[i] - PX, dz = Z[i] - PZ;
            if (AGE[i] > LIFE[i] || dx * dx + dz * dz > R * R || Math.abs(Y[i] - PY) > 14) { spawn(i, st, PX, PY, PZ, false); continue; }
            float ph = PH[i];
            switch (st) {
                case "fireflies":
                    VX[i] += Math.sin(t * 0.9 + ph * 3) * 0.0004 * s60; VZ[i] += Math.cos(t * 0.8 + ph * 5) * 0.0004 * s60; VY[i] += Math.sin(t * 1.3 + ph) * 0.0003 * s60;
                    VX[i] *= 0.98; VY[i] *= 0.98; VZ[i] *= 0.98; break;
                case "snow": VX[i] = Math.sin(t * 0.7 + ph) * 0.008; VZ[i] = Math.cos(t * 0.6 + ph) * 0.008; break;
                case "petals": VX[i] = Math.sin(t * 1.4 + ph) * 0.02 + 0.01; VZ[i] = Math.cos(t * 1.1 + ph) * 0.015; break;
                case "embers": VX[i] += (RNG.nextDouble() - 0.5) * 0.002 * s60; VZ[i] += (RNG.nextDouble() - 0.5) * 0.002 * s60; VX[i] *= 0.97; VZ[i] *= 0.97; break;
                case "orbs": VY[i] = Math.sin(t * 0.8 + ph) * 0.004; break;
                case "bubbles": VX[i] = Math.sin(t * 2 + ph * 3) * 0.006; VZ[i] = Math.cos(t * 1.7 + ph * 2) * 0.006; break;
                case "leaves": VX[i] = Math.sin(t * 1.1 + ph) * 0.025 + 0.012; VZ[i] = Math.cos(t * 0.9 + ph) * 0.02; break;
                case "ash": VX[i] = Math.sin(t * 0.5 + ph) * 0.006 + 0.004; VZ[i] = Math.cos(t * 0.4 + ph) * 0.006; break;
                default: break;
            }
            X[i] += VX[i] * s60; Y[i] += VY[i] * s60; Z[i] += VZ[i] * s60;
        }
        boolean halos = Modules.q() > 0.4f || st.equals("orbs") || st.equals("fireflies");
        for (int pass = halos ? 0 : 1; pass < 2; pass++) {
            vc = vcp.getBuffer(PoisonLayers.GLOW.apply(pass == 0 ? FxTextures.GLOW : FxTextures.DISC));
            for (int i = 0; i < count; i++) {
                float a = Math.min(1, AGE[i] * 1.5f) * Math.min(1, (LIFE[i] - AGE[i]) * 1.5f);
                double x = X[i] - cx, y = Y[i] - cy, z = Z[i] - cz;
                float ph = PH[i], s = SZ[i];
                if (st.equals("fireflies")) a *= 0.35f + 0.65f * (float) Math.max(0, Math.sin(t * 2.2 + ph * 7));
                if (st.equals("embers")) a *= 0.6f + 0.4f * (float) Math.sin(t * 13 + ph * 9);
                if (st.equals("sparkles")) a *= (float) Math.pow(Math.max(0, Math.sin(t * 3.1 + ph * 11)), 3);
                if (a <= 0.01f) continue;
                int c = COL[i];
                if (pass == 0) {
                    float k = st.equals("orbs") ? 1.6f : st.equals("snow") ? 2.2f : st.equals("fireflies") ? 5.5f : 3.6f;
                    int ha = st.equals("snow") || st.equals("petals") ? 40 : st.equals("orbs") ? 120 : 150;
                    quad(x, y, z, s * k, Colors.alpha(c, (int) (ha * a)));
                    continue;
                }
                if (st.equals("orbs")) continue; // pure light, no core
                int core = Colors.alpha(c, (int) ((st.equals("petals") ? 230 : 255) * a));
                if (st.equals("coins")) {
                    double w = Math.abs(Math.cos(t * 4 + ph * 3));
                    stretched(x, y, z, ux * s * 1.2, uy * s * 1.2, uz * s * 1.2, s * (0.2 + w), core);
                } else if (st.equals("petals") || st.equals("leaves")) {
                    double w = Math.abs(Math.sin(t * 2.5 + ph * 4));
                    double ang = t * 1.5 + ph;
                    stretched(x, y, z, Math.cos(ang) * s * 1.4, Math.sin(ang * 0.7) * s * 0.6, Math.sin(ang) * s * 1.4, s * (0.25 + 0.6 * w), core);
                } else quad(x, y, z, s, core);
            }
        }
    }

    private static void spawn(int i, String st, double px, double py, double pz, boolean anywhere) {
        double a = RNG.nextDouble() * Math.PI * 2, r = Math.sqrt(RNG.nextDouble()) * R * 0.95;
        X[i] = px + Math.cos(a) * r; Z[i] = pz + Math.sin(a) * r;
        boolean falls = st.equals("snow") || st.equals("petals") || st.equals("coins") || st.equals("leaves") || st.equals("ash");
        Y[i] = st.equals("fireflies") ? py - 0.5 + RNG.nextDouble() * 4.5 : falls && !anywhere ? py + 6 + RNG.nextDouble() * 6 : st.equals("embers") && !anywhere ? py - 2 + RNG.nextDouble() * 2 : py - 1 + RNG.nextDouble() * 9;
        VX[i] = VY[i] = VZ[i] = 0;
        AGE[i] = 0; PH[i] = RNG.nextFloat() * 6.28f;
        LIFE[i] = 6 + RNG.nextFloat() * 8;
        switch (st) {
            case "fireflies": COL[i] = Colors.lerp(0xFFC8FF6A, Colors.accent(), RNG.nextFloat() * 0.6f); SZ[i] = 0.05f + RNG.nextFloat() * 0.035f; break;
            case "snow": COL[i] = 0xFFF2F8FF; SZ[i] = 0.035f + RNG.nextFloat() * 0.035f; VY[i] = -(0.012 + RNG.nextDouble() * 0.014); LIFE[i] = 30; break;
            case "petals": COL[i] = RNG.nextBoolean() ? 0xFFFF9EC7 : 0xFFFFC9DF; SZ[i] = 0.06f + RNG.nextFloat() * 0.03f; VY[i] = -(0.01 + RNG.nextDouble() * 0.008); LIFE[i] = 30; break;
            case "embers": COL[i] = RNG.nextBoolean() ? 0xFFFF7A1A : 0xFFFFB347; SZ[i] = 0.022f + RNG.nextFloat() * 0.02f; VY[i] = 0.01 + RNG.nextDouble() * 0.02; LIFE[i] = 4 + RNG.nextFloat() * 5; break;
            case "bubbles": COL[i] = Colors.lerp(0xFF8FE8FF, Colors.accent(), RNG.nextFloat() * 0.3f); SZ[i] = 0.04f + RNG.nextFloat() * 0.05f; VY[i] = 0.008 + RNG.nextDouble() * 0.01; LIFE[i] = 8 + RNG.nextFloat() * 6; break;
            case "sparkles": COL[i] = RNG.nextInt(3) == 0 ? Colors.accent() : 0xFFFFFFFF; SZ[i] = 0.03f + RNG.nextFloat() * 0.03f; LIFE[i] = 10; break;
            case "leaves": { int[] lc = { 0xFF7BC74D, 0xFFE8A33A, 0xFFD9622B, 0xFFB8D44A }; COL[i] = lc[RNG.nextInt(4)]; SZ[i] = 0.07f + RNG.nextFloat() * 0.03f; VY[i] = -(0.012 + RNG.nextDouble() * 0.01); LIFE[i] = 30; break; }
            case "ash": COL[i] = RNG.nextBoolean() ? 0xFF8A8A8A : 0xFF5A5A5A; SZ[i] = 0.02f + RNG.nextFloat() * 0.025f; VY[i] = -(0.004 + RNG.nextDouble() * 0.006); LIFE[i] = 30; break;
            case "coins": COL[i] = RNG.nextBoolean() ? 0xFFFFC233 : 0xFFFFDD77; SZ[i] = 0.06f; VY[i] = -(0.02 + RNG.nextDouble() * 0.02); LIFE[i] = 20; break;
            default: COL[i] = Colors.lerp(Colors.accent(), Colors.accent2(), RNG.nextFloat()); SZ[i] = 0.14f + RNG.nextFloat() * 0.18f; break;
        }
        if (anywhere) AGE[i] = RNG.nextFloat() * Math.min(LIFE[i] * 0.5f, 4);
    }

    private Ambient() {}
}
