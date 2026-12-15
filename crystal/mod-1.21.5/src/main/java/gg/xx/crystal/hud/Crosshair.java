package gg.xx.crystal.hud;

import gg.xx.crystal.module.Modules;
import gg.xx.crystal.render.R;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Clean custom crosshair. */
public final class Crosshair {
    public static void draw(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!mc.options.getPerspective().isFirstPerson() || mc.options.hudHidden || mc.getDebugHud().shouldShowDebugHud()) return;
        R.bind(ctx);
        float cx = ctx.getScaledWindowWidth() / 2f, cy = ctx.getScaledWindowHeight() / 2f;
        float s = Modules.CROSS_SIZE.f(), g = Modules.CROSS_GAP.f(), t = Modules.CROSS_THICK.f() / 2f;
        int c = Modules.CROSS_COLOR.get();
        boolean ol = Modules.CROSS_OUTLINE.get();
        int o = 0xC0000000;
        String st = Modules.CROSS_STYLE.get();
        if (st.equals("cross") || st.equals("plus-dot")) {
            float[][] arms = { { cx - t, cy - g - s, cx + t, cy - g }, { cx - t, cy + g, cx + t, cy + g + s }, { cx - g - s, cy - t, cx - g, cy + t }, { cx + g, cy - t, cx + g + s, cy + t } };
            if (ol) for (float[] a : arms) R.rect(a[0] - 0.5f, a[1] - 0.5f, a[2] + 0.5f, a[3] + 0.5f, o);
            for (float[] a : arms) R.rect(a[0], a[1], a[2], a[3], c);
        }
        if (st.equals("dot") || st.equals("plus-dot")) {
            float r = st.equals("dot") ? Math.max(1, s / 3f) : Math.max(0.75f, t * 1.2f);
            if (ol) R.circle(cx, cy, r + 0.6f, o);
            R.circle(cx, cy, r, c);
        }
        if (st.equals("circle")) {
            float r = s + g;
            if (ol) R.ring(cx - r - 0.5f, cy - r - 0.5f, cx + r + 0.5f, cy + r + 0.5f, r + 0.5f, t * 2 + 1, o);
            R.ring(cx - r, cy - r, cx + r, cy + r, r, t * 2, c);
            R.circle(cx, cy, Math.max(0.6f, t), c);
        }
    }

    private Crosshair() {}
}
