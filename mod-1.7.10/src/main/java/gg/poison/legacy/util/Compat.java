package gg.poison.legacy.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.item.ItemStack;

import java.lang.reflect.Field;

/** 1.7.10 equivalents of small 1.8.9 helpers (FPS, ping, GUI item drawing). */
public final class Compat {
    private static ItemRenderer items;
    private static int frames, fps;
    private static long second = System.currentTimeMillis();

    /** Call once per rendered frame. */
    public static void frame() {
        frames++;
        long now = System.currentTimeMillis();
        if (now - second >= 1000) { fps = frames; frames = 0; second = now; }
    }
    public static int fps() { return fps; }

    /** Your own latency from the tab list (the entry class is unmapped on 1.7.10, so read its int field). */
    public static int ping(MinecraftClient mc) {
        try {
            if (mc.getNetworkHandler() == null || mc.field_3805 == null) return 0;
            Object e = null;
            for (Field mf : mc.getNetworkHandler().getClass().getDeclaredFields()) if (java.util.Map.class.isAssignableFrom(mf.getType())) {
                mf.setAccessible(true);
                Object v = ((java.util.Map<?, ?>) mf.get(mc.getNetworkHandler())).get(mc.field_3805.getGameProfile().getName());
                if (v != null) { e = v; break; }
            }
            if (e == null) return 0;
            for (Field f : e.getClass().getDeclaredFields()) if (f.getType() == int.class) { f.setAccessible(true); return f.getInt(e); }
        } catch (Throwable ignored) { }
        return 0;
    }

    private static ItemRenderer items() { if (items == null) items = new ItemRenderer(); return items; }

    public static void item(ItemStack st, float x, float y) {
        MinecraftClient mc = MinecraftClient.getInstance();
        items().method_6920(mc.textRenderer, mc.getTextureManager(), st, (int) x, (int) y);
    }
    public static void overlay(ItemStack st, float x, float y) {
        MinecraftClient mc = MinecraftClient.getInstance();
        items().method_1549(mc.textRenderer, mc.getTextureManager(), st, (int) x, (int) y);
    }

    private Compat() {}
}
