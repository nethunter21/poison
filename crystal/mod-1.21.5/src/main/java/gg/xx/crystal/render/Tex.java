package gg.xx.crystal.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;

/** Generated anti-aliased textures for the glass UI: disc, soft glow and crisp outline rings. */
public final class Tex {
    public static final Identifier GLOW = Identifier.of("xxcrystal", "dynamic/glow");
    public static final Identifier DISC = Identifier.of("xxcrystal", "dynamic/disc");
    private static final int N = 128;
    private static boolean made;
    private static final Map<Integer, Identifier> RINGS = new HashMap<>();

    private static void reg(Identifier id, NativeImage img) {
        NativeImageBackedTexture t = new NativeImageBackedTexture(id::toString, img);
        t.setFilter(true, false);
        MinecraftClient.getInstance().getTextureManager().registerTexture(id, t);
    }

    public static void ensure() {
        if (made) return;
        made = true;
        NativeImage g = new NativeImage(N, N, false), d = new NativeImage(N, N, false);
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            double r = dist(x, y);
            double ga = Math.max(0, 1 - r); ga = ga * ga * (3 - 2 * ga); ga *= ga;
            double da = clamp((1 - r) * N / 2.0 + 0.5);
            g.setColorArgb(x, y, ((int) (ga * 255) << 24) | 0xFFFFFF);
            d.setColorArgb(x, y, ((int) (da * 255) << 24) | 0xFFFFFF);
        }
        reg(GLOW, g);
        reg(DISC, d);
    }

    /** Ring whose stroke is `frac` of the radius (used as a nine-slice corner so stroke stays thin). */
    public static Identifier ring(float frac) {
        int key = Math.max(1, Math.min(64, Math.round(frac * 64)));
        return RINGS.computeIfAbsent(key, k -> {
            Identifier id = Identifier.of("xxcrystal", "dynamic/ring" + k);
            double w = k / 64.0, px = N / 2.0;
            NativeImage img = new NativeImage(N, N, false);
            for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
                double r = dist(x, y);
                double outer = clamp((1 - r) * px + 0.5), inner = clamp((1 - w - r) * px + 0.5);
                double a = Math.max(0, outer - inner);
                img.setColorArgb(x, y, ((int) (a * 255) << 24) | 0xFFFFFF);
            }
            reg(id, img);
            return id;
        });
    }

    private static double dist(int x, int y) {
        double dx = (x + 0.5) / N * 2 - 1, dy = (y + 0.5) / N * 2 - 1;
        return Math.sqrt(dx * dx + dy * dy);
    }
    private static double clamp(double v) { return Math.max(0, Math.min(1, v)); }

    private Tex() {}
}
