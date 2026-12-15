package gg.poison.legacy.gui;

/** Client colour themes (full black UI + two glowing accent colours). Shared by every version. */
public final class Palette {
    public static final String[] IDS =   { "xx",        "cyber",     "mint",      "poison",    "toxic",     "vapor",     "gold",      "blood",     "ice",       "sakura",    "ocean",     "mono",      "rainbow" };
    public static final String[] NAMES = { "XX Signature", "Cyberpunk", "Mint",    "Poison",    "Toxic",     "Vaporwave", "Gold Rush", "Blood Moon", "Glacier",  "Sakura",    "Deep Ocean", "Monochrome", "Prism" };
    private static final int[] A =       { 0xFFB45CFF, 0xFF00E5FF, 0xFF4DFFB4, 0xFFFF8A00, 0xFF7CFF00, 0xFFA855F7, 0xFFFFD23F, 0xFFFF1744, 0xFF7DD3FC, 0xFFFF8FC8, 0xFF2EC5FF, 0xFFF2F2F2, 0 };
    private static final int[] B =       { 0xFFFF3DF0, 0xFFFF2E88, 0xFF1ED98F, 0xFFFF2E88, 0xFF00FFC8, 0xFF16C8FF, 0xFFFF8A00, 0xFFFF6A3D, 0xFFA5B4FC, 0xFFFFD1E8, 0xFF2563EB, 0xFF8A8A8A, 0 };

    public static int index(String id) {
        for (int i = 0; i < IDS.length; i++) if (IDS[i].equals(id)) return i;
        return 0;
    }

    /** {accent, accent2} for a theme id; rainbow animates. */
    public static int[] pair(String id) {
        int i = index(id);
        if (IDS[i].equals("rainbow")) return new int[] { hue(0), hue(0.18f) };
        return new int[] { A[i], B[i] };
    }

    public static int hue(float off) {
        float t = (System.currentTimeMillis() % 100000L) / 1000f;
        return 0xFF000000 | (java.awt.Color.HSBtoRGB((t * 0.08f + off) % 1f, 0.75f, 1f) & 0xFFFFFF);
    }

    private Palette() {}
}
