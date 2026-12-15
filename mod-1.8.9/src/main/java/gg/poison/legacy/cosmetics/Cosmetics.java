package gg.poison.legacy.cosmetics;

/**
 * 3D cosmetics, version independent. Drawn on YOUR OWN player model only, in model pixels
 * (+Y down, -Z = front, feet at y=24). The version backend fills a Rig with the model's live
 * head/body transforms so everything follows animations, sneaking and head rotation.
 */
public final class Cosmetics {
    public static final class Rig {
        /** pivot x,y,z (pixels) + rotation x,y,z (radians), exactly as the vanilla model parts. */
        public final float[] head = new float[6], body = new float[6];
        public float t, move, beat, sneakY, vy;
        public boolean airborne;
        public int accent = 0xFFB45CFF, accent2 = 0xFFFF3DF0;
    }

    private static float sin(double a) { return (float) Math.sin(a); }
    private static float cos(double a) { return (float) Math.cos(a); }

    public static void render(Pen p, Rig r, String hat, String face, String halo, String wings, String back, String aura, String pet) {
        p.push();
        p.translate(0, r.sneakY, 0);
        if (!"none".equals(wings) || !"none".equals(back)) {
            p.push();
            p.part(r.body[0], r.body[1], r.body[2], r.body[3], r.body[4], r.body[5]);
            if (!"none".equals(back)) back(p, r, back);
            if (!"none".equals(wings)) wings(p, r, wings);
            p.pop();
        }
        if (!"none".equals(hat) || !"none".equals(face) || !"none".equals(halo)) {
            p.push();
            p.part(r.head[0], r.head[1], r.head[2], r.head[3], r.head[4], r.head[5]);
            if (!"none".equals(hat)) hat(p, r, hat);
            if (!"none".equals(face)) face(p, r, face);
            if (!"none".equals(halo)) halo(p, r, halo);
            p.pop();
        }
        if (!"none".equals(aura)) aura(p, r, aura);
        if (!"none".equals(pet)) pet(p, r, pet);
        p.pop();
    }

    // ================================================================== HATS (head space, top at y=-8)
    static void hat(Pen p, Rig r, String id) {
        float t = r.t;
        switch (id) {
            case "crown": {
                p.push(); p.translate(0, -7.6f, 0);
                p.cylinder(4.7f, 4.9f, 2.4f, 8, 0xFFE6B422, false);
                p.cylinder(4.75f, 4.75f, 0.6f, 8, 0xFFFFE07A, false);
                p.push(); p.translate(0, -2.4f, 0); p.ring(0, 4.4f, 4.95f, 8, 0xFFFFD34D); p.pop();
                int[] gems = { 0xFFFF2E4D, 0xFF2EC5FF, 0xFF22FF7A, 0xFFB45CFF };
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4 + Math.PI / 8;
                    float x = cos(a) * 4.6f, z = sin(a) * 4.6f;
                    p.push(); p.translate(x, -2.3f, z); p.cone(0.95f, i % 2 == 0 ? 3.2f : 2.2f, 6, 0xFFFFC93C); p.pop();
                    p.push(); p.translate(x, -2.3f - (i % 2 == 0 ? 3.4f : 2.4f), z); p.sphere(0.45f, 8, 0xFFFFF2C0); p.pop();
                    p.push(); p.translate(cos(a) * 4.95f, -1.2f, sin(a) * 4.95f); p.rotY((float) -Math.toDegrees(a) + 90);
                    int g = gems[i % 4]; p.gem(0.7f, 0.9f, g); p.glow = true; p.gem(1.1f, 1.3f, Pen.a(g, 90)); p.glow = false; p.pop();
                }
                p.glow = true; p.ring(-2.4f, 4.6f, 6.5f, 16, Pen.a(0xFFFFD34D, 35 + (int) (25 * sin(t * 3)))); p.glow = false;
                p.pop();
                break;
            }
            case "tophat": {
                p.push(); p.translate(0, -7.8f, 0);
                p.cylinder(6.6f, 6.6f, 0.6f, 24, 0xFF141418, true);
                p.translate(0, -0.6f, 0);
                p.cylinder(3.9f, 4.1f, 1.4f, 24, 0xFFB01030, false);
                p.cylinder(3.8f, 4.0f, 7.2f, 24, 0xFF18181E, true);
                p.translate(-3.4f, -0.7f, -2.0f); p.box(-0.1f, -0.9f, -0.6f, 0.6f, 0.9f, 0.6f, 0xFFFFD34D);
                p.pop();
                break;
            }
            case "wizard": {
                p.push(); p.translate(0, -7.6f, 0);
                p.cylinder(7.2f, 7.2f, 0.5f, 24, 0xFF2A1060, true);
                p.ring(-0.51f, 4.6f, 7.2f, 24, 0xFF3A1A80);
                float rr = 4.6f, y = 0;
                int seg = 6;
                for (int i = 0; i < seg; i++) {
                    float h = 2.4f, r2 = rr * 0.72f;
                    p.translate(0, y, 0);
                    p.cylinder(rr, r2, h, 16, i % 2 == 0 ? 0xFF3A1A80 : 0xFF341672, false);
                    p.translate(0, -h, 0);
                    p.rotX(-9 - i * 3); p.rotZ(4);
                    rr = r2; y = 0;
                }
                p.cone(rr, 2f, 12, 0xFF3A1A80);
                p.pop();
                p.push(); p.translate(0, -8.4f, 0);
                p.cylinder(4.75f, 4.75f, 1.1f, 24, 0xFFFFD34D, false);
                p.pop();
                for (int i = 0; i < 5; i++) {
                    double a = t * 0.6 + i * 1.256;
                    p.push(); p.translate(cos(a) * 3.2f, -10 - i * 1.8f, sin(a) * 3.2f); p.rotY(t * 90 + i * 40);
                    p.glow = true; p.gem(0.5f, 0.5f, 0xFFFFE07A); p.gem(1.0f, 1.0f, 0x50FFE07A); p.glow = false; p.pop();
                }
                break;
            }
            case "catears": {
                for (int s = -1; s <= 1; s += 2) {
                    p.push(); p.translate(s * 2.7f, -7.9f, -0.5f); p.rotZ(s * (12 + 6 * sin(t * 1.3 + s))); p.rotX(-6);
                    ear(p, 2.0f, 3.4f, 1.0f, 0xFF1A1A1E, 0xFFFF8FB8);
                    p.pop();
                }
                break;
            }
            case "bunny": {
                for (int s = -1; s <= 1; s += 2) {
                    float flop = s > 0 ? 25 + 8 * sin(t * 1.7) : 6 + 3 * sin(t * 2.1);
                    p.push(); p.translate(s * 2f, -7.8f, 0); p.rotZ(s * 8); p.rotX(-10);
                    p.box(-1.1f, -5f, -0.5f, 1.1f, 0, 0.5f, 0xFFF4F4F8);
                    p.box(-0.6f, -4.6f, -0.62f, 0.6f, -0.4f, -0.5f, 0xFFFFB8D0);
                    p.translate(0, -5f, 0); p.rotX(-flop);
                    p.box(-1.1f, -4.2f, -0.5f, 1.1f, 0, 0.5f, 0xFFF4F4F8);
                    p.box(-0.6f, -3.8f, -0.62f, 0.6f, -0.2f, -0.5f, 0xFFFFB8D0);
                    p.pop();
                }
                break;
            }
            case "horns": {
                for (int s = -1; s <= 1; s += 2) {
                    p.push(); p.translate(s * 3.2f, -7.4f, -1.2f); p.rotZ(s * 35);
                    float w = 1.9f;
                    for (int i = 0; i < 9; i++) {
                        int c = Pen.mix(0xFF2A0A0A, 0xFFE8D8C8, i / 8f);
                        p.box(-w / 2, -1.4f, -w / 2, w / 2, 0, w / 2, c);
                        p.translate(0, -1.2f, 0); p.rotZ(-s * 12); p.rotX(-7);
                        w *= 0.86f;
                    }
                    p.glow = true; p.sphere(0.6f, 8, 0x60FF3030); p.glow = false;
                    p.pop();
                }
                break;
            }
            case "headphones": {
                p.push();
                int band = 0xFF16161C;
                for (int i = 0; i <= 12; i++) {
                    double a = Math.PI * i / 12;
                    float x = -cos(a) * 5.0f, y = -4.2f - sin(a) * 5.0f;
                    p.cbox(x, y, 0, 1.4f, 1.4f, 1.6f, i == 6 ? 0xFF2A2A34 : band);
                }
                p.glow = true;
                for (int i = 1; i < 12; i++) {
                    double a = Math.PI * i / 12;
                    p.cbox(-cos(a) * 5.75f, -4.2f - sin(a) * 5.75f, 0, 0.3f, 0.3f, 1.65f, Pen.a(r.accent, 150));
                }
                p.glow = false;
                for (int s = -1; s <= 1; s += 2) {
                    p.push(); p.translate(s * 4.4f, -3.4f, 0); p.rotZ(90);
                    p.translate(0, s < 0 ? 0 : 1.8f, 0);
                    p.cylinder(2.6f, 2.6f, 1.8f, 16, 0xFF1E1E26, true);
                    p.pop();
                    p.push(); p.translate(s * 6.25f, -3.4f, 0); p.rotZ(90);
                    float pulse = 0.5f + 0.5f * Math.min(1, r.beat * 1.6f);
                    p.glow = true; p.ring(0, 1.6f, 2.5f, 24, Pen.a(r.accent, (int) (120 + 135 * pulse))); p.ring(0, 2.5f, 3.6f, 24, Pen.a(r.accent, (int) (50 * pulse))); p.glow = false;
                    p.pop();
                }
                p.pop();
                break;
            }
            case "viking": {
                p.push(); p.translate(0, -5.5f, 0);
                p.push(); p.scale(1, 0.8f, 1); p.translate(0, -1.5f, 0); hemi(p, 4.9f, 0xFF8A8F99); p.pop();
                p.cylinder(4.95f, 4.95f, 1.2f, 16, 0xFF6A5030, false);
                for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4; p.push(); p.translate(cos(a) * 5.0f, -0.6f, sin(a) * 5.0f); p.sphere(0.35f, 6, 0xFFD8B050); p.pop(); }
                p.box(-0.6f, -1, -5.4f, 0.6f, 3.4f, -4.9f, 0xFF8A8F99);
                for (int s = -1; s <= 1; s += 2) {
                    p.push(); p.translate(s * 4.4f, -3.2f, 0); p.rotZ(s * 70);
                    float w = 1.8f;
                    for (int i = 0; i < 7; i++) {
                        p.box(-w / 2, -1.5f, -w / 2, w / 2, 0, w / 2, Pen.mix(0xFFF0E6D2, 0xFFC8B898, i / 6f));
                        p.translate(0, -1.3f, 0); p.rotZ(-s * 16); w *= 0.85f;
                    }
                    p.pop();
                }
                p.pop();
                break;
            }
            case "party": {
                p.push(); p.translate(0, -7.8f, 0); p.rotZ(-10);
                float rr = 3.2f;
                int[] cols = { 0xFFFF3DF0, 0xFF2EC5FF, 0xFFFFD34D, 0xFF22FF7A };
                for (int i = 0; i < 4; i++) { float r2 = rr - 0.8f; p.cylinder(rr, r2, 2f, 16, cols[i], false); p.translate(0, -2f, 0); rr = r2; }
                p.translate(0, -0.6f, 0); p.sphere(1.2f, 10, 0xFFFFFFFF);
                p.pop();
                break;
            }
            case "santa": {
                p.push(); p.translate(0, -7.8f, 0);
                p.translate(0, 0.4f, 0); p.torus(4.6f, 0.9f, 16, 8, 0xFFF6F6F6);
                p.translate(0, -0.6f, 0);
                float rr = 4.4f;
                for (int i = 0; i < 5; i++) { float r2 = rr * 0.72f; p.cylinder(rr, r2, 1.8f, 16, 0xFFD81E2A, false); p.translate(0, -1.8f, 0); p.rotZ(18); p.rotX(5); rr = r2; }
                p.translate(0, -0.4f, 0); p.sphere(1.3f, 10, 0xFFFFFFFF);
                p.pop();
                break;
            }
            case "cowboy": {
                p.push(); p.translate(0, -7.6f, 0);
                // curled brim
                for (int i = 0; i < 32; i++) {
                    double a1 = i * Math.PI / 16, a2 = (i + 1) * Math.PI / 16;
                    float c1 = cos(a1), s1 = sin(a1), c2 = cos(a2), s2 = sin(a2);
                    float lift1 = c1 * c1 * 1.8f, lift2 = c2 * c2 * 1.8f;
                    p.quad(c1 * 4.2f, 0, s1 * 4.2f, c2 * 4.2f, 0, s2 * 4.2f, c2 * 8.6f, -lift2, s2 * 7.2f, c1 * 8.6f, -lift1, s1 * 7.2f, 0xFF8A5A30);
                }
                p.cylinder(4.3f, 3.9f, 1.0f, 16, 0xFF2A1A10, false);
                p.translate(0, -1.0f, 0);
                p.cylinder(3.9f, 3.4f, 3.6f, 16, 0xFF9A6A38, false);
                p.translate(0, -3.6f, 0); p.push(); p.scale(1, 0.35f, 1); hemi(p, 3.4f, 0xFF8A5A30); p.pop();
                p.pop();
                break;
            }
            case "minerhelmet": {
                p.push(); p.translate(0, -6.2f, 0);
                p.push(); p.scale(1, 0.85f, 1); hemi(p, 5.0f, 0xFFF2C21C); p.pop();
                p.cylinder(5.6f, 5.6f, 0.5f, 16, 0xFFD8A810, true);
                p.box(-0.4f, -4.4f, -0.4f, 0.4f, -2f, 0.4f, 0xFFFFE07A);
                p.push(); p.translate(0, -2.4f, -4.6f); p.rotX(90);
                p.cylinder(1.4f, 1.4f, 1.6f, 12, 0xFF2A2A2A, true);
                p.translate(0, -1.62f, 0); p.glow = true; p.ring(0, 0, 1.2f, 12, 0xFFFFF6C0); p.glow = false;
                p.pop();
                // light cone
                p.push(); p.translate(0, -2.4f, -6.3f); p.rotX(90); p.glow = true;
                p.cylinder(1.2f, 6f, 22f, 16, Pen.a(0xFFFFF0B0, 22), false);
                p.glow = false; p.pop();
                // btc badge
                p.push(); p.translate(3.6f, -2.6f, -3.4f); p.rotY(-45); p.rotX(90); p.cylinder(1f, 1f, 0.3f, 12, 0xFFF7931A, true); p.pop();
                p.pop();
                break;
            }
            case "beanie": {
                p.push(); p.translate(0, -6.2f, 0);
                p.cylinder(4.75f, 4.75f, 2.2f, 24, 0xFF1E3A5F, false);
                for (int i = 0; i < 24; i++) { double a = i * Math.PI / 12; p.push(); p.translate(cos(a) * 4.8f, -1.1f, sin(a) * 4.8f); p.rotY((float) -Math.toDegrees(a)); p.box(-0.1f, -1.1f, -0.25f, 0.1f, 1.1f, 0.25f, 0xFF2A4A75); p.pop(); }
                p.translate(0, -2.2f, 0);
                p.push(); p.scale(1, 0.75f, 1); hemi(p, 4.6f, 0xFFFF3B4E); p.pop();
                p.translate(0, -3.6f, 0); p.sphere(1.5f, 10, 0xFFF0F0F0);
                p.pop();
                break;
            }
        }
    }

    private static void ear(Pen p, float w, float h, float d, int c, int inner) {
        p.tri(-w, 0, 0, w, 0, 0, 0, -h, 0, c);
        p.tri(-w, 0, d, w, 0, d, 0, -h, d * 0.3f, c);
        p.quad(-w, 0, 0, 0, -h, 0, 0, -h, d * 0.3f, -w, 0, d, Pen.shade(c, 0.8f));
        p.quad(w, 0, 0, 0, -h, 0, 0, -h, d * 0.3f, w, 0, d, Pen.shade(c, 0.8f));
        p.tri(-w * 0.55f, -0.2f, -0.05f, w * 0.55f, -0.2f, -0.05f, 0, -h * 0.7f, -0.05f, inner);
    }

    /** Upper half sphere (dome), base at y=0, top at y=-r. */
    private static void hemi(Pen p, float r, int c) {
        int rings = 6;
        for (int a = 0; a < rings; a++) {
            double t1 = Math.PI / 2 * a / rings, t2 = Math.PI / 2 * (a + 1) / rings;
            float y1 = -sin(t1) * r, y2 = -sin(t2) * r, q1 = cos(t1) * r, q2 = cos(t2) * r;
            int col = Pen.shade(c, 0.75f + 0.4f * a / rings);
            for (int i = 0; i < 20; i++) {
                double b1 = i * Math.PI / 10, b2 = (i + 1) * Math.PI / 10;
                p.quad(cos(b1) * q1, y1, sin(b1) * q1, cos(b2) * q1, y1, sin(b2) * q1, cos(b2) * q2, y2, sin(b2) * q2, cos(b1) * q2, y2, sin(b1) * q2, Pen.shade(col, 0.92f + 0.08f * cos(b1)));
            }
        }
    }

    // ================================================================== FACE (head space, front z=-4)
    static void face(Pen p, Rig r, String id) {
        float t = r.t;
        switch (id) {
            case "shades": {
                int k = 0xFF0A0A0C;
                p.box(-4.4f, -4.6f, -4.7f, 4.4f, -4.0f, -4.35f, k);
                for (int s = -1; s <= 1; s += 2) {
                    float x = s * 2.1f;
                    p.box(x - 1.8f, -4.0f, -4.7f, x + 1.8f, -2.9f, -4.35f, k);
                    p.box(x - 1.4f, -2.9f, -4.7f, x + 1.4f, -2.3f, -4.35f, k);
                    p.box(x - 1.3f, -3.85f, -4.76f, x - 0.5f, -3.4f, -4.7f, 0xFFFFFFFF);
                }
                p.box(-4.45f, -4.5f, -4.35f, -4.35f, -4.0f, 1.5f, k);
                p.box(4.35f, -4.5f, -4.35f, 4.45f, -4.0f, 1.5f, k);
                break;
            }
            case "visor": {
                int c = r.accent;
                for (int i = 0; i < 12; i++) {
                    double a1 = Math.PI * (0.18 + 0.64 * i / 12), a2 = Math.PI * (0.18 + 0.64 * (i + 1) / 12);
                    float x1 = -cos(a1) * 5.2f, z1 = -sin(a1) * 5.2f, x2 = -cos(a2) * 5.2f, z2 = -sin(a2) * 5.2f;
                    p.quad(x1, -4.9f, z1 + 0.4f, x2, -4.9f, z2 + 0.4f, x2, -2.6f, z2 + 0.4f, x1, -2.6f, z1 + 0.4f, Pen.a(0xFF050508, 235));
                    p.glow = true;
                    float scan = (sin(t * 4 - i * 0.5) * 0.5f + 0.5f);
                    p.quad(x1, -3.9f, z1 + 0.35f, x2, -3.9f, z2 + 0.35f, x2, -3.6f, z2 + 0.35f, x1, -3.6f, z1 + 0.35f, Pen.a(c, (int) (120 + 135 * scan)));
                    p.quad(x1, -5.0f, z1 + 0.38f, x2, -5.0f, z2 + 0.38f, x2, -4.85f, z2 + 0.38f, x1, -4.85f, z1 + 0.38f, Pen.a(c, 200));
                    p.quad(x1, -2.65f, z1 + 0.38f, x2, -2.65f, z2 + 0.38f, x2, -2.5f, z2 + 0.38f, x1, -2.5f, z1 + 0.38f, Pen.a(c, 200));
                    p.glow = false;
                }
                break;
            }
            case "ninjamask": {
                int c = 0xFF141418;
                p.box(-4.35f, -3.0f, -4.35f, 4.35f, 0.2f, 4.35f, c);
                p.box(-4.4f, -5.6f, -4.4f, 4.4f, -4.9f, 4.4f, 0xFFB01030);
                for (int s = -1; s <= 1; s += 2) {
                    p.push(); p.translate(s * 1.0f, -5.25f, 4.4f); p.rotX(30 + 10 * sin(t * 3 + s)); p.rotZ(s * 10);
                    p.box(-0.5f, 0, -0.2f, 0.5f, 6f, 0.2f, 0xFFB01030);
                    p.pop();
                }
                break;
            }
            case "monocle": {
                p.push(); p.translate(-2.0f, -3.5f, -4.6f); p.rotX(90);
                p.torus(1.5f, 0.28f, 16, 6, 0xFFFFD34D);
                p.ring(0, 0, 1.4f, 16, 0x40DDF6FF);
                p.pop();
                for (int i = 0; i < 8; i++) {
                    float a = i / 8f, b = (i + 1) / 8f;
                    p.rod(-3.4f + a * 0.2f, -3.5f + a * 6 + sin(a * 3) * 1.5f, -4.6f + a * 2, -3.4f + b * 0.2f, -3.5f + b * 6 + sin(b * 3) * 1.5f, -4.6f + b * 2, 0.22f, 0xFFE0B030);
                }
                break;
            }
            case "lasereyes": {
                float flick = 0.8f + 0.2f * sin(t * 30) + 0.4f * r.beat;
                p.glow = true;
                for (int s = -1; s <= 1; s += 2) {
                    float x = s * 2f;
                    p.cbox(x, -3.5f, -4.4f, 1.6f, 1.0f, 0.3f, 0xFFFF2020);
                    p.push(); p.translate(x, -3.5f, -4.6f); p.rotX(90); p.flare(3.2f, Pen.a(0xFFFF4040, (int) (200 * Math.min(1, flick)))); p.pop();
                    p.rod(x, -3.5f, -4.6f, x * 1.4f, -3.5f, -60f, 0.5f, 1.4f, Pen.a(0xFFFFE0E0, (int) (220 * Math.min(1, flick))));
                    p.rod(x, -3.5f, -4.6f, x * 1.4f, -3.5f, -60f, 1.4f, 3.6f, Pen.a(0xFFFF1A1A, (int) (110 * Math.min(1, flick))));
                    p.rod(x, -3.5f, -4.6f, x * 1.4f, -3.5f, -60f, 3f, 7f, Pen.a(0xFFFF1A1A, (int) (30 * Math.min(1, flick))));
                }
                p.glow = false;
                break;
            }
        }
    }

    // ================================================================== HALOS (head space)
    static void halo(Pen p, Rig r, String id) {
        float t = r.t;
        p.push();
        p.translate(0, -11.5f + sin(t * 2) * 0.5f, 0);
        p.rotX(8); p.rotZ(sin(t * 0.8) * 4);
        switch (id) {
            case "goldhalo":
                p.torus(4.4f, 0.55f, 32, 8, 0xFFFFD34D);
                p.glow = true; p.torus(4.4f, 1.1f, 32, 6, 0x50FFE07A); p.torus(4.4f, 2.0f, 32, 6, 0x18FFE07A); p.glow = false;
                break;
            case "neonhalo": {
                p.glow = true;
                int c = r.accent;
                p.torus(4.6f, 0.35f, 32, 6, Pen.a(c, 255));
                p.torus(4.6f, 0.9f, 32, 6, Pen.a(c, 90));
                p.torus(4.6f, 1.8f, 32, 6, Pen.a(r.accent2, 30));
                p.glow = false;
                break;
            }
            case "coinring": {
                p.rotY(t * 50);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    p.push(); p.translate(cos(a) * 5.2f, sin(t * 3 + i) * 0.6f, sin(a) * 5.2f); p.rotY((float) -Math.toDegrees(a)); p.rotX(90); p.rotY(t * 200 + i * 30);
                    coin(p, 1.3f);
                    p.pop();
                }
                break;
            }
            case "thorns": {
                p.torus(4.4f, 0.45f, 24, 6, 0xFF3A2414);
                p.rotY(25); p.torus(4.5f, 0.35f, 24, 6, 0xFF2A1A0E);
                for (int i = 0; i < 14; i++) {
                    double a = i * Math.PI * 2 / 14;
                    p.push(); p.translate(cos(a) * 4.5f, 0, sin(a) * 4.5f); p.rotY((float) -Math.toDegrees(a)); p.rotZ(i % 2 == 0 ? 70 : -60);
                    p.cone(0.3f, 1.6f, 4, 0xFF4A3020); p.pop();
                }
                break;
            }
            case "rainbowhalo": {
                p.rotY(t * 40);
                for (int i = 0; i < 24; i++) {
                    double a = i * Math.PI / 12;
                    int c = Pen.hsv((i / 24f + t * 0.2f) % 1f, 0.8f, 1f);
                    p.push(); p.translate(cos(a) * 4.6f, 0, sin(a) * 4.6f); p.rotY((float) -Math.toDegrees(a));
                    p.cbox(0, 0, 0, 0.8f, 0.8f, 1.3f, c);
                    p.glow = true; p.cbox(0, 0, 0, 1.8f, 1.8f, 2.0f, Pen.a(c, 60)); p.glow = false;
                    p.pop();
                }
                break;
            }
        }
        p.pop();
    }

    /** Gold coin facing +-Y with an embossed B. */
    private static void coin(Pen p, float rad) {
        p.push();
        p.translate(0, 0.2f, 0);
        p.cylinder(rad, rad, 0.4f, 16, 0xFFE0A21A, true);
        p.translate(0, -0.42f, 0);
        p.ring(0, rad * 0.75f, rad * 0.85f, 16, 0xFFB8780A);
        float s = rad / 1.3f;
        p.box(-0.45f * s, -0.08f, -0.7f * s, -0.25f * s, 0, 0.7f * s, 0xFFFFF0B0);
        p.box(-0.45f * s, -0.08f, -0.7f * s, 0.3f * s, 0, -0.5f * s, 0xFFFFF0B0);
        p.box(-0.45f * s, -0.08f, -0.1f * s, 0.35f * s, 0, 0.1f * s, 0xFFFFF0B0);
        p.box(-0.45f * s, -0.08f, 0.5f * s, 0.35f * s, 0, 0.7f * s, 0xFFFFF0B0);
        p.box(0.25f * s, -0.08f, -0.6f * s, 0.45f * s, 0, 0.6f * s, 0xFFFFF0B0);
        p.translate(0, 0.42f, 0);
        p.glow = true; p.cylinder(rad * 1.4f, rad * 1.4f, 0.05f, 16, 0x30FFD34D, true); p.glow = false;
        p.pop();
    }

    // ================================================================== WINGS (body space, back z=+2)
    static void wings(Pen p, Rig r, String id) {
        float t = r.t;
        float speed = r.airborne ? 9 : 2.2f + r.move * 3;
        float amp = r.airborne ? 26 : 8 + r.move * 8;
        float flap = sin(t * speed) * amp;
        for (int s = -1; s <= 1; s += 2) {
            p.push();
            p.translate(s * 1.6f, 2.5f, 2.6f);
            p.rotY(-s * (22 + flap));
            p.rotZ(s * 6);
            switch (id) {
                case "angel": featherWing(p, s, 0xFFFFFFFF, 0xFFD8E2F0, 0xFFFFD34D, false, 1f); break;
                case "phoenix": featherWing(p, s, 0xFFFFE070, 0xFFFF3A00, 0xFFFF8A00, true, 1.05f); break;
                case "neonwings": neonWing(p, s, r.accent, r.accent2, t); break;
                case "demon": membraneWing(p, s, 0xFF1A0A0E, 0xE0400812, 0xFFFF2030, false); break;
                case "dragonwings": membraneWing(p, s, 0xFF0E2A14, 0xE01E4A16, 0xFF7CFF3A, true); break;
                case "butterfly": butterfly(p, s, t); break;
                case "crystal": crystal(p, s, t); break;
            }
            p.pop();
        }
    }

    private static void featherWing(Pen p, int s, int root, int tip, int glowCol, boolean fire, float scale) {
        p.scale(scale);
        // arm bone arching up and out
        int n = 10;
        float[] ax = new float[n], ay = new float[n];
        for (int j = 0; j < n; j++) {
            float u = j / (n - 1f);
            ax[j] = s * (u * 15f);
            ay[j] = -(sin(u * Math.PI * 0.85) * 7f + u * 3f);
        }
        for (int j = 0; j + 1 < n; j++) p.rod(ax[j], ay[j], 0, ax[j + 1], ay[j + 1], 0, 1.3f - j * 0.08f, Pen.mix(root, tip, j / (float) n));
        for (int layer = 2; layer >= 0; layer--) {
            float lenMul = layer == 0 ? 1f : layer == 1 ? 0.62f : 0.36f;
            float z = 0.35f * layer;
            for (int j = 0; j < n; j++) {
                float u = j / (n - 1f);
                double ang = Math.toRadians(-8 + 62 * u); // feathers hang down, sweeping out at the tip
                float len = (7f + 12f * (float) Math.pow(u, 1.3)) * lenMul;
                float bx = ax[j], by = ay[j];
                float tx = bx + s * sin(ang) * len, ty = by + cos(ang) * len;
                float nx = -(ty - by) / len, ny = (tx - bx) / len; // perpendicular in plane
                float w = 1.7f + 0.6f * u * lenMul;
                int cRoot = Pen.shade(Pen.mix(root, tip, u * 0.6f + layer * 0.12f), 1f - layer * 0.08f);
                int cTip = Pen.mix(root, tip, 0.5f + u * 0.5f);
                p.quad4(bx + nx * w * 0.5f, by + ny * w * 0.5f, z, cRoot, bx - nx * w * 0.5f, by - ny * w * 0.5f, z, cRoot,
                        tx - nx * w * 0.2f, ty - ny * w * 0.2f, z, cTip, tx + nx * w * 0.2f, ty + ny * w * 0.2f, z, cTip);
                if (layer == 0) {
                    p.glow = true;
                    float gl = fire ? 0.6f + 0.4f * sin(System.nanoTime() / 1.2e8 + j) : 0.5f;
                    p.rod(tx - (tx - bx) * 0.25f, ty - (ty - by) * 0.25f, z - 0.05f, tx, ty, z - 0.05f, 0.9f, 0.3f, Pen.a(glowCol, (int) (150 * gl)));
                    p.glow = false;
                }
            }
        }
        if (fire) {
            p.glow = true;
            for (int i = 0; i < 6; i++) {
                float ph = (System.nanoTime() / 1e9f * 0.7f + i / 6f) % 1f;
                p.push(); p.translate(s * (4 + i * 2.2f), 14 - ph * 26, 1); p.flare(1.2f * (1 - ph), Pen.a(0xFFFFB040, (int) (200 * (1 - ph)))); p.pop();
            }
            p.glow = false;
        }
    }

    private static void neonWing(Pen p, int s, int c1, int c2, float t) {
        p.glow = true;
        int n = 7;
        float px = 0, py = 0;
        for (int j = 1; j <= n; j++) {
            float u = j / (float) n;
            float x = s * u * 15f, y = -(sin(u * Math.PI * 0.85) * 7f + u * 3f);
            int c = Pen.mix(c1, c2, u);
            p.rod(px, py, 0, x, y, 0, 0.5f, c);
            p.rod(px, py, 0, x, y, 0, 1.6f, Pen.a(c, 50));
            float len = 6 + 12 * u;
            double ang = Math.toRadians(-8 + 62 * u);
            float tx = x + s * sin(ang) * len, ty = y + cos(ang) * len;
            float pulse = 0.5f + 0.5f * sin(t * 4 - j * 0.6);
            p.rod(x, y, 0, tx, ty, 0, 0.35f, Pen.a(c, (int) (140 + 115 * pulse)));
            p.rod(x, y, 0, tx, ty, 0, 1.2f, Pen.a(c, (int) (40 * pulse)));
            p.push(); p.translate(tx, ty, 0); p.flare(1.2f, Pen.a(c, 200)); p.pop();
            px = x; py = y;
        }
        // faint fill
        float[] pts = new float[(n + 1) * 2];
        for (int j = 0; j <= n; j++) {
            float u = j / (float) n;
            float x = s * u * 15f, y = -(sin(u * Math.PI * 0.85) * 7f + u * 3f);
            double ang = Math.toRadians(-8 + 62 * u);
            float len = 6 + 12 * u;
            pts[j * 2] = x + s * sin(ang) * len; pts[j * 2 + 1] = y + cos(ang) * len;
        }
        p.fan(0, 2, pts, Pen.a(c1, 40), Pen.a(c2, 12));
        p.glow = false;
    }

    private static void membraneWing(Pen p, int s, int bone, int skin, int accent, boolean dragon) {
        float ex = s * 6, ey = -5, wx = s * 12, wy = -9;
        p.rod(0, 0, 0, ex, ey, 0, 1.4f, bone);
        p.rod(ex, ey, 0, wx, wy, 0, 1.1f, bone);
        p.push(); p.translate(wx, wy - 0.8f, 0); p.cone(0.5f, 2.2f, 4, 0xFFE8E0D0); p.pop();
        float[][] tips = { { s * 21, -6 }, { s * 22, 2 }, { s * 18, 10 }, { s * 11, 15 }, { s * 4, 15 } };
        float[] mem = new float[(tips.length + 1) * 2];
        int k = 0;
        for (int i = 0; i < tips.length; i++) {
            p.rod(wx, wy, 0, tips[i][0], tips[i][1], 0, 0.7f, 0.25f, bone);
            mem[k++] = tips[i][0]; mem[k++] = tips[i][1];
        }
        mem[k++] = s * 0.5f; mem[k] = 9;
        // membrane fan from the wrist + a root triangle back to the body
        p.fan(wx, wy, mem, skin, Pen.shade(skin, 0.6f));
        p.quad(0, 0, 0.1f, wx, wy, 0.1f, s * 4, 15, 0.1f, s * 0.5f, 9, 0.1f, Pen.shade(skin, 0.8f));
        // scalloped edge glow
        p.glow = true;
        for (int i = 0; i + 1 < tips.length; i++) {
            float mx = (tips[i][0] + tips[i + 1][0]) / 2 - s * 1.2f, my = (tips[i][1] + tips[i + 1][1]) / 2 - 1.0f;
            p.rod(tips[i][0], tips[i][1], -0.1f, mx, my, -0.1f, 0.35f, Pen.a(accent, 160));
            p.rod(mx, my, -0.1f, tips[i + 1][0], tips[i + 1][1], -0.1f, 0.35f, Pen.a(accent, 160));
        }
        if (dragon) for (int i = 0; i < tips.length; i++) { p.push(); p.translate(tips[i][0], tips[i][1], 0); p.flare(0.9f, Pen.a(accent, 180)); p.pop(); }
        p.glow = false;
    }

    private static void butterfly(Pen p, int s, float t) {
        float[] up = new float[26], lo = new float[22];
        for (int i = 0; i < 13; i++) {
            double a = Math.toRadians(-100 + i * 9);
            float rr = 13 + 3 * sin(i * 0.5);
            up[i * 2] = s * Math.abs(sin(a + Math.PI / 2)) * rr; up[i * 2 + 1] = -cos(a + Math.PI / 2) * rr * 0.9f - 2;
        }
        for (int i = 0; i < 11; i++) {
            double a = Math.toRadians(10 + i * 9);
            float rr = 9;
            lo[i * 2] = s * cos(a) * rr * 0.9f; lo[i * 2 + 1] = sin(a) * rr + 1;
        }
        p.fan(0, 0, up, 0xF0FF4FD8, 0xF02EC5FF);
        p.fan(0, 1, lo, 0xF0B45CFF, 0xF0FF8A00);
        p.glow = true;
        p.push(); p.translate(s * 8, -7, -0.2f); p.flare(2.4f, 0x90FFFFFF); p.pop();
        p.push(); p.translate(s * 5, 6, -0.2f); p.flare(1.8f, 0x90FFE07A); p.pop();
        for (int i = 0; i + 1 < 13; i++) p.rod(up[i * 2], up[i * 2 + 1], -0.1f, up[i * 2 + 2], up[i * 2 + 3], -0.1f, 0.4f, 0xA0FFFFFF);
        p.glow = false;
        p.rod(0, -2, 0, s * 10, -7, 0, 0.35f, 0xFF1A1A1A);
    }

    private static void crystal(Pen p, int s, float t) {
        for (int i = 0; i < 7; i++) {
            float u = i / 6f;
            double ang = Math.toRadians(-60 + u * 95);
            float len = 9 + 9 * sin(u * Math.PI);
            float dx = s * cos(ang) * len, dy = sin(ang) * len;
            p.push();
            p.translate(dx * 0.55f, dy * 0.55f, 0.2f * i);
            p.rotZ((float) Math.toDegrees(Math.atan2(dy, dx)) - 90);
            p.scale(1, len * 0.28f, 0.55f);
            int c = Pen.mix(0xFFBFF3FF, 0xFF6FA8FF, u);
            p.gem(1.6f, 1.8f, Pen.a(c, 200));
            p.glow = true; p.gem(2.4f, 2.2f, Pen.a(c, 40 + (int) (30 * sin(t * 3 + i)))); p.glow = false;
            p.pop();
        }
    }

    // ================================================================== BACK (body space)
    static void back(Pen p, Rig r, String id) {
        float t = r.t;
        switch (id) {
            case "katana": {
                for (int s = -1; s <= 1; s += 2) {
                    p.push(); p.translate(0, 6, 2.6f + (s > 0 ? 0.6f : 0)); p.rotZ(s * 38);
                    p.box(-0.6f, -10f, -0.35f, 0.6f, 9f, 0.35f, 0xFF16161C);
                    p.box(-0.65f, 2f, -0.4f, 0.65f, 2.6f, 0.4f, 0xFFB01030);
                    p.box(-1.4f, -10.6f, -0.6f, 1.4f, -10f, 0.6f, 0xFFD8B050);
                    p.box(-0.45f, -15.5f, -0.4f, 0.45f, -10.6f, 0.4f, 0xFF2A1A12);
                    for (int i = 0; i < 6; i++) p.box(-0.5f, -15f + i * 0.8f, -0.45f, 0.5f, -14.6f + i * 0.8f, 0.45f, 0xFFE8E0D0);
                    p.box(-0.5f, -16f, -0.45f, 0.5f, -15.5f, 0.45f, 0xFFD8B050);
                    p.pop();
                }
                break;
            }
            case "jetpack": {
                p.push(); p.translate(0, 1.5f, 2.2f);
                p.box(-3.2f, 0, 0, 3.2f, 7, 1.2f, 0xFF3A3F48);
                for (int s = -1; s <= 1; s += 2) {
                    p.push(); p.translate(s * 2.2f, 9.5f, 2.6f);
                    p.cylinder(1.9f, 1.9f, 9f, 16, 0xFFC8CCD4, false);
                    p.push(); p.translate(0, -9f, 0); p.sphere(1.9f, 12, 0xFFC8CCD4); p.pop();
                    p.cylinder(2.0f, 2.0f, 1.0f, 16, 0xFFFF3B4E, false);
                    p.translate(0, -5f, 0); p.cylinder(2.0f, 2.0f, 0.6f, 16, 0xFF2A2A2A, false);
                    p.translate(0, 5f, 0);
                    p.cylinder(1.2f, 1.6f, -1.6f, 12, 0xFF2A2A2A, false);
                    float power = r.airborne ? (r.vy < 0 ? 1f : 0.6f) : 0.25f + 0.25f * r.move;
                    float fl = 0.8f + 0.2f * sin(t * 40 + s);
                    p.glow = true;
                    p.translate(0, 1.6f, 0);
                    p.cylinder(1.3f, 0.1f, -(6 + 10 * power) * fl, 12, Pen.a(0xFF40C8FF, 150), false);
                    p.cylinder(0.7f, 0.05f, -(4 + 6 * power) * fl, 12, Pen.a(0xFFFFFFFF, 200), false);
                    p.cylinder(2.2f, 0.4f, -(8 + 14 * power) * fl, 12, Pen.a(0xFFFF8A00, 60), false);
                    p.glow = false;
                    p.pop();
                }
                p.pop();
                break;
            }
            case "guitar": {
                p.push(); p.translate(0, 7, 3.0f); p.rotZ(-35);
                p.push(); p.translate(0, 5, 0); p.scale(1, 1, 0.3f); p.rotX(90); p.cylinder(4.2f, 4.2f, 3f, 20, 0xFFE82E5A, true); p.pop();
                p.push(); p.translate(0, 1, 0); p.scale(1, 1, 0.3f); p.rotX(90); p.cylinder(3.2f, 3.2f, 3f, 20, 0xFFE82E5A, true); p.pop();
                p.box(-1.6f, 3.6f, -1.0f, 1.6f, 6.4f, -0.95f, 0xFF16161C);
                p.box(-0.7f, -14, -0.2f, 0.7f, 3, 0.6f, 0xFF3A2414);
                p.box(-1.1f, -17, -0.2f, 1.1f, -14, 0.6f, 0xFF16161C);
                p.glow = true;
                for (int i = 0; i < 4; i++) p.box(-0.45f + i * 0.3f, -14, -0.32f, -0.4f + i * 0.3f, 6, -0.25f, Pen.a(r.accent, 200));
                p.glow = false;
                p.pop();
                break;
            }
            case "backpack": {
                p.push(); p.translate(0, 1, 2.1f);
                p.box(-3.6f, 0, 0, 3.6f, 9.5f, 3.6f, 0xFF6A4A2A);
                p.box(-3.7f, -0.5f, -0.1f, 3.7f, 2.0f, 3.8f, 0xFF4A321C);
                p.box(-2.6f, 5, 3.6f, 2.6f, 8.5f, 4.8f, 0xFF7A5A36);
                p.box(-0.5f, 5.6f, 4.8f, 0.5f, 6.4f, 5.0f, 0xFFD8B050);
                p.push(); p.translate(0, -0.4f, 1.8f); p.rotZ(90); p.translate(0, 4.2f, 0); p.cylinder(1.3f, 1.3f, 8.4f, 12, 0xFF2E5A3A, true); p.pop();
                p.pop();
                break;
            }
            case "quiver": {
                p.push(); p.translate(1, 6, 3.6f); p.rotZ(25);
                p.cylinder(1.8f, 2.0f, 12, 12, 0xFF5A3A1E, true);
                p.cylinder(1.9f, 1.9f, 1, 12, 0xFFD8B050, false);
                p.push(); p.translate(0, -11, 0); p.cylinder(1.9f, 1.9f, 1, 12, 0xFFD8B050, false); p.pop();
                for (int i = 0; i < 5; i++) {
                    float ax = cos(i * 1.3) * 0.9f, az = sin(i * 1.3) * 0.9f;
                    p.rod(ax, -10, az, ax * 1.3f, -15.5f, az * 1.3f, 0.3f, 0xFFD8C8A8);
                    p.push(); p.translate(ax * 1.3f, -15f, az * 1.3f);
                    p.quad(0, 0, 0, 0, -2.5f, 0, 0.9f, -0.5f, 0, 0.9f, 1, 0, 0xFF22C870);
                    p.quad(0, 0, 0, 0, -2.5f, 0, 0, -0.5f, 0.9f, 0, 1, 0.9f, 0xFF1AA058);
                    p.pop();
                }
                p.pop();
                break;
            }
            case "miningrig": {
                p.push(); p.translate(0, 0.5f, 2.2f);
                p.box(-4.2f, 0, 0, 4.2f, 11, 3.2f, 0xFF1A1C22);
                for (int k = 0; k < 2; k++) {
                    float y = 2.8f + k * 5.2f;
                    for (int s = -1; s <= 1; s += 2) {
                        p.push(); p.translate(s * 2.1f, y, 3.25f); p.rotX(90);
                        p.ring(0, 1.6f, 2.0f, 16, 0xFF2A2E38);
                        p.rotY(t * 900 * (k == 0 ? 1 : -1));
                        for (int b = 0; b < 5; b++) { p.rotY(72); p.quad(0, 0, 0, 1.6f, -0.05f, -0.5f, 1.6f, -0.05f, 0.5f, 0.2f, 0, 0.3f, 0xFF3A3F4A); }
                        p.glow = true; p.ring(0.1f, 1.95f, 2.25f, 16, Pen.a(Pen.hsv((t * 0.2f + k * 0.3f + s * 0.1f) % 1f, 0.9f, 1f), 230)); p.glow = false;
                        p.pop();
                    }
                }
                p.glow = true;
                for (int i = 0; i < 6; i++) p.cbox(-3.4f + i * 1.35f, 10.2f, 3.25f, 0.6f, 0.4f, 0.1f, ((int) (t * 6) + i) % 3 == 0 ? 0xFF22FF7A : 0x6022FF7A);
                p.glow = false;
                p.push(); p.translate(0, -0.2f, 1.6f); coin(p, 1.4f); p.pop();
                p.pop();
                break;
            }
        }
    }

    // ================================================================== AURAS (root space)
    static void aura(Pen p, Rig r, String id) {
        float t = r.t;
        p.glow = true;
        switch (id) {
            case "flame": {
                for (int i = 0; i < 14; i++) {
                    double a = i * Math.PI * 2 / 14 + t * 0.8;
                    float h = 6 + 5 * (0.5f + 0.5f * sin(t * 7 + i * 1.7)) + 3 * r.beat;
                    p.push(); p.translate(cos(a) * 7, 24, sin(a) * 7);
                    p.cylinder(1.6f, 0.05f, h, 6, 0x50FF5A00, false);
                    p.cylinder(0.8f, 0.05f, h * 0.6f, 6, 0x90FFD060, false);
                    p.pop();
                }
                for (int i = 0; i < 12; i++) {
                    float ph = (t * 0.5f + i / 12f) % 1f;
                    double a = i * 2.39;
                    p.push(); p.translate(cos(a) * (5 + ph * 3), 24 - ph * 30, sin(a) * (5 + ph * 3)); p.rotY(-(float) Math.toDegrees(a));
                    p.cbox(0, 0, 0, 0.6f, 0.6f, 0.6f, Pen.a(0xFFFFB040, (int) (255 * (1 - ph))));
                    p.pop();
                }
                p.ring(23.9f, 4, 10, 24, 0x30FF5A00);
                break;
            }
            case "frostaura": {
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4 + t * 0.7;
                    p.push(); p.translate(cos(a) * 9, 12 + sin(t * 2 + i) * 3, sin(a) * 9); p.rotY(t * 60 + i * 20); p.scale(1, 2.2f, 1);
                    p.glow = false; p.gem(1.0f, 1.2f, 0xD0BFF3FF); p.glow = true; p.gem(1.8f, 1.8f, 0x30BFF3FF);
                    p.pop();
                }
                for (int i = 0; i < 16; i++) {
                    float ph = (t * 0.25f + i / 16f) % 1f;
                    double a = i * 2.39 + t * 0.2;
                    p.push(); p.translate(cos(a) * 8, -4 + ph * 28, sin(a) * 8); p.cbox(0, 0, 0, 0.5f, 0.5f, 0.5f, Pen.a(0xFFFFFFFF, (int) (220 * sin(ph * Math.PI)))); p.pop();
                }
                p.ring(23.9f, 3, 11, 24, 0x30BFF3FF);
                break;
            }
            case "coinrain": {
                p.glow = false;
                for (int i = 0; i < 12; i++) {
                    float ph = (t * 0.45f + i / 12f) % 1f;
                    double a = i * 2.39;
                    float rad = 7 + (i % 3) * 2;
                    p.push(); p.translate(cos(a) * rad, -14 + ph * 38, sin(a) * rad); p.rotZ(90); p.rotX(t * 260 + i * 40);
                    p.alpha = Math.min(1, Math.min(ph * 6, (1 - ph) * 6));
                    coin(p, 1.2f);
                    p.alpha = 1;
                    p.pop();
                }
                break;
            }
            case "storm": {
                long seed = (long) (t * 9);
                for (int b = 0; b < 3; b++) {
                    java.util.Random rnd = new java.util.Random(seed * 31 + b);
                    double a = rnd.nextDouble() * Math.PI * 2;
                    float x = cos(a) * 8, z = sin(a) * 8, y = -8;
                    for (int k = 0; k < 8; k++) {
                        float nx = x + (rnd.nextFloat() - 0.5f) * 5, nz = z + (rnd.nextFloat() - 0.5f) * 5, ny = y + 4;
                        p.rod(x, y, z, nx, ny, nz, 0.35f, 0xF0E0F6FF);
                        p.rod(x, y, z, nx, ny, nz, 1.6f, 0x407FD8FF);
                        x = nx; y = ny; z = nz;
                    }
                }
                for (int i = 0; i < 3; i++) {
                    p.push(); p.translate(0, 4 + i * 8, 0); p.rotY(t * 120 * (i % 2 == 0 ? 1 : -1));
                    p.torus(9, 0.25f, 32, 4, 0x707FD8FF);
                    p.pop();
                }
                break;
            }
            case "hearts": {
                p.glow = false;
                for (int i = 0; i < 9; i++) {
                    float ph = (t * 0.3f + i / 9f) % 1f;
                    double a = i * 2.39 + t * 0.5;
                    p.push(); p.translate(cos(a) * 9, 20 - ph * 34, sin(a) * 9); p.rotY(-(float) Math.toDegrees(a) + 90 + sin(t * 3 + i) * 20);
                    p.alpha = sin(ph * Math.PI);
                    float sz = 0.45f;
                    int c = i % 3 == 0 ? 0xFFFF8FB8 : 0xFFFF2E5A;
                    int[] rows = { 0x36, 0x7F, 0x7F, 0x3E, 0x1C, 0x08 };
                    for (int ry = 0; ry < rows.length; ry++) for (int rx = 0; rx < 7; rx++) if ((rows[ry] & (0x40 >> rx)) != 0)
                        p.box((rx - 3.5f) * sz, (ry - 3) * sz, -sz / 2, (rx - 2.5f) * sz, (ry - 2) * sz, sz / 2, c);
                    p.alpha = 1;
                    p.pop();
                }
                break;
            }
            case "orbit": {
                for (int i = 0; i < 3; i++) {
                    int c = i == 0 ? r.accent : i == 1 ? r.accent2 : 0xFFFFFFFF;
                    p.push(); p.translate(0, 12, 0); p.rotX(60 * (i - 1)); p.rotZ(25);
                    p.torus(11, 0.12f, 48, 3, Pen.a(c, 60));
                    for (int k = 0; k < 10; k++) {
                        double a = t * (1.6 + i * 0.4) - k * 0.09;
                        p.push(); p.translate(cos(a) * 11, 0, sin(a) * 11);
                        float sz = k == 0 ? 1.3f : 1.0f - k * 0.08f;
                        p.cbox(0, 0, 0, sz, sz, sz, Pen.a(c, k == 0 ? 255 : 160 - k * 15));
                        if (k == 0) p.sphere(2.6f, 8, Pen.a(c, 50));
                        p.pop();
                    }
                    p.pop();
                }
                break;
            }
        }
        p.glow = false;
    }

    // ================================================================== PETS (root space)
    static void pet(Pen p, Rig r, String id) {
        float t = r.t;
        p.push();
        p.translate(-12, -6 + sin(t * 2.2) * 1.6f, 4);
        p.rotY(sin(t * 0.7) * 20);
        switch (id) {
            case "btcpet": {
                p.push(); p.rotY(t * 120); p.rotX(90); coin(p, 3.2f); p.pop();
                p.glow = true; p.sphere(5.5f, 10, 0x20FFD34D); p.glow = false;
                break;
            }
            case "ghost": {
                p.alpha = 0.85f;
                p.push(); p.translate(0, -1, 0); hemi(p, 3.6f, 0xFFF4F4FF); p.pop();
                p.cylinder(3.6f, 3.6f, -3.5f, 16, 0xFFF4F4FF, false);
                for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4; p.push(); p.translate(cos(a) * 3, 2.6f + sin(t * 6 + i) * 0.6f, sin(a) * 3); p.cone(1.1f, -1.8f, 6, 0xFFF4F4FF); p.pop(); }
                p.alpha = 1;
                p.box(-2f, -2.6f, -3.7f, -0.8f, -1.0f, -3.4f, 0xFF101018);
                p.box(0.8f, -2.6f, -3.7f, 2f, -1.0f, -3.4f, 0xFF101018);
                p.box(-0.8f, 0.2f, -3.7f, 0.8f, 1.2f, -3.4f, 0xFF101018);
                p.glow = true; p.sphere(5.5f, 10, 0x18C0D0FF); p.glow = false;
                break;
            }
            case "slime": {
                float sq = 1 + 0.15f * sin(t * 5);
                p.push(); p.scale(1 / (float) Math.sqrt(sq), sq, 1 / (float) Math.sqrt(sq));
                p.cbox(0, 0, 0, 2.6f, 2.6f, 2.6f, 0xFF3AAA3A);
                p.box(-1.6f, -0.8f, -1.45f, -0.6f, 0.2f, -1.3f, 0xFF101810);
                p.box(0.6f, -0.8f, -1.45f, 1.6f, 0.2f, -1.3f, 0xFF101810);
                p.alpha = 0.6f; p.cbox(0, 0, 0, 5.2f, 5.2f, 5.2f, 0xFF6AFF6A); p.alpha = 1;
                p.glow = true; p.cbox(0, 0, 0, 6f, 6f, 6f, 0x186AFF6A); p.glow = false;
                p.pop();
                break;
            }
            case "fairy": {
                p.glow = true;
                p.sphere(1.0f, 10, 0xFFFFFFFF);
                p.sphere(2.2f, 10, Pen.a(r.accent, 120));
                p.sphere(4.5f, 10, Pen.a(r.accent, 30));
                float f = sin(t * 30) * 35;
                for (int s = -1; s <= 1; s += 2) {
                    p.push(); p.rotY(s * (30 + f));
                    p.fan(0, 0, new float[] { s * 1, -4, s * 4, -3.5f, s * 4.5f, -1, s * 2, 0.5f }, Pen.a(0xFFFFFFFF, 150), Pen.a(r.accent2, 80));
                    p.fan(0, 0, new float[] { s * 2, 0.5f, s * 3, 2.5f, s * 1, 3 }, Pen.a(0xFFFFFFFF, 130), Pen.a(r.accent2, 60));
                    p.pop();
                }
                for (int i = 0; i < 8; i++) {
                    float ph = (t * 0.8f + i / 8f) % 1f;
                    p.push(); p.translate(sin(i * 2.1 + t) * 2, ph * 10, 4 + ph * 4); p.cbox(0, 0, 0, 0.5f, 0.5f, 0.5f, Pen.a(0xFFFFE07A, (int) (255 * (1 - ph)))); p.pop();
                }
                p.glow = false;
                break;
            }
            case "ufo": {
                p.rotY(t * 60);
                p.push(); p.scale(1, 0.32f, 1); p.sphere(5f, 16, 0xFFB8C0CC); p.pop();
                p.push(); p.translate(0, -1.2f, 0); p.alpha = 0.75f; hemi(p, 2.4f, 0xFF7FD8FF); p.alpha = 1; p.pop();
                p.push(); p.translate(0, -1.8f, 0); p.box(-0.6f, -0.6f, -0.6f, 0.6f, 0.6f, 0.6f, 0xFF3AFF6A); p.pop();
                p.glow = true;
                for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4; boolean on = ((int) (t * 8) + i) % 4 == 0; p.push(); p.translate(cos(a) * 4.2f, 0.4f, sin(a) * 4.2f); p.sphere(0.45f, 6, on ? 0xFFFFE07A : 0x80FF3DF0); p.pop(); }
                p.push(); p.translate(0, 1.2f, 0); p.cylinder(1.4f, 4.5f, -16, 16, 0x1A7FFFB0, false); p.pop();
                p.glow = false;
                break;
            }
            case "bee": {
                for (int i = 0; i < 4; i++) p.cbox(0, 0, -1.5f + i * 1.0f, 3, 3, 1.0f, i % 2 == 0 ? 0xFFFFC820 : 0xFF1A1A1A);
                p.cbox(0, -0.2f, -2.6f, 2.4f, 2.4f, 1.2f, 0xFF1A1A1A);
                p.box(-0.9f, -0.9f, -3.25f, -0.3f, -0.3f, -3.15f, 0xFFFFFFFF);
                p.box(0.3f, -0.9f, -3.25f, 0.9f, -0.3f, -3.15f, 0xFFFFFFFF);
                p.push(); p.translate(0, 0, 2.6f); p.rotX(90); p.cone(0.4f, 1.2f, 4, 0xFF1A1A1A); p.pop();
                float f = sin(t * 40) * 40;
                for (int s = -1; s <= 1; s += 2) {
                    p.push(); p.translate(s * 0.6f, -1.5f, 0); p.rotZ(s * (20 + f));
                    p.alpha = 0.7f; p.quad(0, 0, -1, s * 3.2f, -0.6f, -1.4f, s * 3.4f, -0.6f, 1.0f, 0, 0, 0.8f, 0xFFDDEEFF); p.alpha = 1;
                    p.pop();
                }
                break;
            }
            case "drone": {
                p.cbox(0, 0, 0, 3.2f, 1.2f, 3.2f, 0xFF22252C);
                p.cbox(0, -0.75f, 0, 1.6f, 0.4f, 1.6f, 0xFF3A3F4A);
                for (int i = 0; i < 4; i++) {
                    double a = Math.PI / 4 + i * Math.PI / 2;
                    float x = cos(a) * 4, z = sin(a) * 4;
                    p.rod(0, 0, 0, x, -0.3f, z, 0.6f, 0xFF2A2E38);
                    p.push(); p.translate(x, -0.8f, z); p.cylinder(0.5f, 0.5f, 0.6f, 8, 0xFF1A1A1A, true);
                    p.translate(0, -0.65f, 0); p.rotY(t * 1600 + i * 40);
                    p.box(-2.2f, -0.05f, -0.35f, 2.2f, 0.05f, 0.35f, 0xFF4A4F5A);
                    p.glow = true; p.ring(0, 2.0f, 2.3f, 16, 0x207FD8FF); p.glow = false;
                    p.pop();
                }
                p.glow = true;
                p.cbox(0, 0, -1.65f, 1.6f, 0.4f, 0.1f, ((int) (t * 3)) % 2 == 0 ? 0xFF22FF7A : 0xFFF7931A);
                p.push(); p.translate(0, 0.62f, 0); p.ring(0, 0, 0.8f, 12, 0xFFF7931A); p.pop();
                p.glow = false;
                break;
            }
        }
        p.pop();
    }

    private Cosmetics() {}
}
