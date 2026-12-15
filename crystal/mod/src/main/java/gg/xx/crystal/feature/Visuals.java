package gg.xx.crystal.feature;

import gg.xx.crystal.mixin.OverlayTextureAccessor;
import gg.xx.crystal.mixin.SimpleOptionAccessor;
import gg.xx.crystal.module.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;

/** Per-tick visual state: fullbright gamma and the custom hurt-flash colour. */
public final class Visuals {
    private static boolean bright;
    private static double savedGamma = 0.5;
    private static int hitKey = Integer.MIN_VALUE;

    public static void tick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options == null) return;
        var gamma = (SimpleOptionAccessor) (Object) mc.options.getGamma();
        boolean want = Modules.FULLBRIGHT.on();
        if (want && !bright) { savedGamma = (Double) gamma.xx$get(); gamma.xx$set(12.0); bright = true; }
        else if (!want && bright) { gamma.xx$set(savedGamma); bright = false; }
        hitColor(mc);
    }

    /** Vanilla's gamma is restored before options are written so 12.0 never lands in options.txt. */
    public static void beforeOptionsWrite() {
        if (!bright) return;
        ((SimpleOptionAccessor) (Object) MinecraftClient.getInstance().options.getGamma()).xx$set(savedGamma);
    }
    public static void afterOptionsWrite() {
        if (!bright) return;
        ((SimpleOptionAccessor) (Object) MinecraftClient.getInstance().options.getGamma()).xx$set(12.0);
    }

    private static void hitColor(MinecraftClient mc) {
        if (mc.gameRenderer == null) return;
        int c = Modules.HIT_COLOR.on() ? (Modules.HIT_COLOR_C.get() & 0xFFFFFF) | ((int) (Modules.HIT_COLOR_A.f() / 100f * 255) << 24) : 0xB2FF0000;
        if (c == hitKey) return;
        hitKey = c;
        NativeImageBackedTexture tex = ((OverlayTextureAccessor) mc.gameRenderer.getOverlayTexture()).xx$texture();
        NativeImage img = tex.getImage();
        if (img == null) return;
        for (int y = 0; y < 8; y++) for (int x = 0; x < 16; x++) img.setColorArgb(x, y, c);
        tex.upload();
    }

    private Visuals() {}
}
