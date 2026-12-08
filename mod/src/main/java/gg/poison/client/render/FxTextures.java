package gg.poison.client.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

/** Generated textures: soft radial glow, anti-aliased disc, and the procedural sky. */
public final class FxTextures {
    public static final Identifier GLOW = Identifier.of("poison", "dynamic/glow");
    public static final Identifier DISC = Identifier.of("poison", "dynamic/disc");
    public static final Identifier SKY = Identifier.of("poison", "dynamic/sky");
    private static boolean made;
    private static NativeImageBackedTexture sky;

    public static void ensure() {
        if (made) return;
        made = true;
        int n = 64;
        NativeImage g = new NativeImage(n, n, false), d = new NativeImage(n, n, false);
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            double dx = (x + 0.5) / n * 2 - 1, dy = (y + 0.5) / n * 2 - 1, r = Math.sqrt(dx * dx + dy * dy);
            double ga = Math.max(0, 1 - r); ga = ga * ga * (3 - 2 * ga); ga *= ga;            // smooth gaussian-like falloff
            double da = Math.max(0, Math.min(1, (1 - r) * n / 2.0));                            // 1px anti-aliased edge
            g.setColorArgb(x, y, ((int) (ga * 255) << 24) | 0xFFFFFF);
            d.setColorArgb(x, y, ((int) (da * 255) << 24) | 0xFFFFFF);
        }
        MinecraftClient.getInstance().getTextureManager().registerTexture(GLOW, new NativeImageBackedTexture(g));
        MinecraftClient.getInstance().getTextureManager().registerTexture(DISC, new NativeImageBackedTexture(d));
    }

    public static void setSky(int[] argb, int w, int h) {
        NativeImage img = new NativeImage(w, h, false);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) img.setColorArgb(x, y, argb[y * w + x]);
        if (sky != null) { sky.setImage(img); sky.upload(); return; }
        sky = new NativeImageBackedTexture(img);
        MinecraftClient.getInstance().getTextureManager().registerTexture(SKY, sky);
    }

    private FxTextures() {}
}
