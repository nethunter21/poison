package gg.xx.crystal.render;

import gg.xx.crystal.mixin.DrawContextAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

/** Immediate-mode drawing for the glass UI and HUD. Call bind(ctx) once per frame. */
public final class R {
    public static DrawContext ctx;
    public static final Identifier INTER = Identifier.of("xxcrystal", "inter");
    public static final Identifier INTER_BOLD = Identifier.of("xxcrystal", "inter_bold");

    public static void bind(DrawContext c) { ctx = c; Tex.ensure(); }
    private static Matrix4f m() { return ctx.getMatrices().peek().getPositionMatrix(); }
    private static VertexConsumer buf(RenderLayer l) { return ((DrawContextAccessor) ctx).xx$vertexConsumers().getBuffer(l); }

    // ------------------------------------------------------------------ colour
    public static int a(int c, int alpha) { return (Math.max(0, Math.min(255, alpha)) << 24) | (c & 0xFFFFFF); }
    public static int a(int c, float mul) { return a(c, (int) (((c >>> 24) & 255) * mul)); }
    public static int mix(int x, int y, float t) {
        t = Math.max(0, Math.min(1, t));
        int r = 0;
        for (int s = 0; s <= 24; s += 8) {
            int ca = (x >>> s) & 255, cb = (y >>> s) & 255;
            r |= Math.round(ca + (cb - ca) * t) << s;
        }
        return r;
    }

    // ------------------------------------------------------------------ shapes
    public static void quad(float x1, float y1, float x2, float y2, int tl, int tr, int br, int bl) {
        VertexConsumer vc = buf(RenderLayer.getGui());
        Matrix4f m = m();
        vc.vertex(m, x1, y1, 0).color(tl);
        vc.vertex(m, x1, y2, 0).color(bl);
        vc.vertex(m, x2, y2, 0).color(br);
        vc.vertex(m, x2, y1, 0).color(tr);
    }
    public static void rect(float x1, float y1, float x2, float y2, int c) { quad(x1, y1, x2, y2, c, c, c, c); }
    public static void hgrad(float x1, float y1, float x2, float y2, int l, int r) { quad(x1, y1, x2, y2, l, r, r, l); }
    public static void vgrad(float x1, float y1, float x2, float y2, int t, int b) { quad(x1, y1, x2, y2, t, t, b, b); }

    private static void nine(Identifier tex, float x1, float y1, float x2, float y2, float b, int col, int colBottom) { nine(tex, x1, y1, x2, y2, b, col, colBottom, 7); }
    private static void nine(Identifier tex, float x1, float y1, float x2, float y2, float b, int col, int colBottom, int colMask) {
        if ((col >>> 24) == 0 && (colBottom >>> 24) == 0) return;
        if (x2 - x1 < 2 * b) { float mm = (x1 + x2) / 2; x1 = mm - b; x2 = mm + b; }
        if (y2 - y1 < 2 * b) { float mm = (y1 + y2) / 2; y1 = mm - b; y2 = mm + b; }
        float[] xs = { x1, x1 + b, x2 - b, x2 }, ys = { y1, y1 + b, y2 - b, y2 }, us = { 0, 0.5f, 0.5f, 1 };
        int[] cs = new int[4];
        for (int j = 0; j < 4; j++) cs[j] = col == colBottom ? col : mix(col, colBottom, (ys[j] - y1) / Math.max(1, y2 - y1));
        VertexConsumer vc = buf(RenderLayer.getGuiTextured(tex));
        Matrix4f m = m();
        for (int j = 0; j < 3; j++) for (int i = 0; i < 3; i++) {
            if ((colMask & (1 << i)) == 0) continue;
            vc.vertex(m, xs[i], ys[j], 0).texture(us[i], us[j]).color(cs[j]);
            vc.vertex(m, xs[i], ys[j + 1], 0).texture(us[i], us[j + 1]).color(cs[j + 1]);
            vc.vertex(m, xs[i + 1], ys[j + 1], 0).texture(us[i + 1], us[j + 1]).color(cs[j + 1]);
            vc.vertex(m, xs[i + 1], ys[j], 0).texture(us[i + 1], us[j]).color(cs[j]);
        }
    }
    private static float rad(float x1, float y1, float x2, float y2, float r) { return Math.max(0.5f, Math.min(r, Math.min(x2 - x1, y2 - y1) / 2f)); }

    public static void round(float x1, float y1, float x2, float y2, float r, int c) { nine(Tex.DISC, x1, y1, x2, y2, rad(x1, y1, x2, y2, r), c, c); }
    public static void roundV(float x1, float y1, float x2, float y2, float r, int top, int bottom) { nine(Tex.DISC, x1, y1, x2, y2, rad(x1, y1, x2, y2, r), top, bottom); }
    /** Rounded rect with a left-to-right gradient (rounded fill tinted by a gradient overlay clipped to the middle). */
    public static void hgradRound(float x1, float y1, float x2, float y2, float r, int l, int rgt) {
        r = rad(x1, y1, x2, y2, r);
        if (x2 - x1 <= 2 * r + 0.5f) { round(x1, y1, x2, y2, r, mix(l, rgt, 0.5f)); return; }
        nine(Tex.DISC, x1, y1, x2, y2, r, l, l, 1);
        hgrad(x1 + r, y1, x2 - r, y2, l, rgt);
        nine(Tex.DISC, x1, y1, x2, y2, r, rgt, rgt, 4);
    }
    public static void pill(float x1, float y1, float x2, float y2, int c) { round(x1, y1, x2, y2, (y2 - y1) / 2f, c); }
    /** Crisp rounded outline, stroke `w` gui px. */
    public static void ring(float x1, float y1, float x2, float y2, float r, float w, int c) { ringV(x1, y1, x2, y2, r, w, c, c); }
    public static void ringV(float x1, float y1, float x2, float y2, float r, float w, int top, int bottom) {
        r = rad(x1, y1, x2, y2, r);
        r = Math.max(r, w * 1.2f);
        nine(Tex.ring(w / r), x1, y1, x2, y2, r, top, bottom);
    }
    public static void glow(float x1, float y1, float x2, float y2, float r, float size, int c) {
        if (size <= 0) return;
        float inset = rad(x1, y1, x2, y2, r), b = size + inset;
        nine(Tex.GLOW, x1 + inset - b, y1 + inset - b, x2 - inset + b, y2 - inset + b, b, c, c);
    }
    public static void blob(float cx, float cy, float r, int c) { nine(Tex.GLOW, cx - r, cy - r, cx + r, cy + r, r, c, c); }
    public static void circle(float cx, float cy, float r, int c) { round(cx - r, cy - r, cx + r, cy + r, r, c); }

    /** Frosted backdrop: the blurred world behind (x1,y1)-(x2,y2), clipped to rounded corners. */
    public static void backdrop(float x1, float y1, float x2, float y2, float r) {
        if (!Blur.ready()) return;
        Matrix4f m = m();
        float sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        VertexConsumer vc = buf(RenderLayer.getGuiTextured(Blur.TEX));
        r = rad(x1, y1, x2, y2, r);
        int rows = Math.max(1, (int) Math.ceil(r * 2));
        float step = r / rows;
        // top corner rows, middle, bottom corner rows
        for (int i = 0; i < rows; i++) {
            float ya = y1 + i * step, yb = ya + step, dy = r - (i + 0.5f) * step;
            float in = r - (float) Math.sqrt(Math.max(0, r * r - dy * dy));
            bquad(vc, m, x1 + in, ya, x2 - in, yb, sw, sh);
            bquad(vc, m, x1 + in, y2 - (i + 1) * step, x2 - in, y2 - i * step, sw, sh);
        }
        bquad(vc, m, x1, y1 + r, x2, y2 - r, sw, sh);
    }
    private static final org.joml.Vector3f TMP = new org.joml.Vector3f();
    private static void bv(VertexConsumer vc, Matrix4f m, float x, float y, float sw, float sh) {
        m.transformPosition(x, y, 0, TMP);
        vc.vertex(m, x, y, 0).texture(TMP.x / sw, 1 - TMP.y / sh).color(0xFFFFFFFF);
    }
    private static void bquad(VertexConsumer vc, Matrix4f m, float x1, float y1, float x2, float y2, float sw, float sh) {
        if (y2 <= y1 || x2 <= x1) return;
        bv(vc, m, x1, y1, sw, sh); bv(vc, m, x1, y2, sw, sh); bv(vc, m, x2, y2, sw, sh); bv(vc, m, x2, y1, sw, sh);
    }

    /** A frosted glass card: translucent tinted fill, top sheen, hairline border. */
    public static void glass(float x1, float y1, float x2, float y2, float r, float alpha) {
        int fill = a(0x0C0C14, (int) (alpha * 255));
        roundV(x1, y1, x2, y2, r, a(0x1A1A26, (int) (alpha * 255)), fill);
        ringV(x1, y1, x2, y2, r, 1f, 0x2EFFFFFF, 0x0EFFFFFF);
    }

    // ------------------------------------------------------------------ text
    public static Text t(String s, boolean bold) { return Text.literal(s).styled(st -> st.withFont(bold ? INTER_BOLD : INTER)); }
    public static void text(String s, float x, float y, int c, float size, boolean bold) { text(s, x, y, c, size, bold, false); }
    public static void text(String s, float x, float y, int c, float size, boolean bold, boolean shadow) {
        if ((c >>> 24) < 4) return;
        var ms = ctx.getMatrices();
        ms.push();
        ms.translate(x, y, 0);
        float sc = size / 8f;
        ms.scale(sc, sc, 1);
        ctx.drawText(MinecraftClient.getInstance().textRenderer, t(s, bold), 0, 0, c, shadow);
        ms.pop();
    }
    public static float width(String s, float size, boolean bold) { return MinecraftClient.getInstance().textRenderer.getWidth(t(s, bold)) * size / 8f; }
    public static void center(String s, float cx, float y, int c, float size, boolean bold) { text(s, cx - width(s, size, bold) / 2f, y, c, size, bold); }
    public static void right(String s, float rx, float y, int c, float size, boolean bold) { text(s, rx - width(s, size, bold), y, c, size, bold); }
    public static String clip(String s, float max, float size, boolean bold) {
        if (width(s, size, bold) <= max) return s;
        while (s.length() > 1 && width(s + "…", size, bold) > max) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    // ------------------------------------------------------------------ misc
    public static void item(ItemStack s, float x, float y, float size) {
        var ms = ctx.getMatrices();
        ms.push();
        ms.translate(x, y, 0);
        ms.scale(size / 16f, size / 16f, 1);
        ctx.drawItem(s, 0, 0);
        ms.pop();
    }
    public static void scissor(float x1, float y1, float x2, float y2) { ctx.enableScissor((int) x1, (int) y1, (int) Math.ceil(x2), (int) Math.ceil(y2)); }
    public static void noScissor() { ctx.disableScissor(); }
    public static void push() { ctx.getMatrices().push(); }
    public static void pop() { ctx.getMatrices().pop(); }
    public static void translate(float x, float y) { ctx.getMatrices().translate(x, y, 0); }
    public static void scale(float s) { ctx.getMatrices().scale(s, s, 1); }

    /** Tiny vector icons (drawn from shapes, no textures needed). */
    public static void icon(String name, float cx, float cy, float s, int c) {
        float h = s / 2f, w = Math.max(1f, s / 9f);
        switch (name) {
            case "crystal": {
                // diamond with inner facet
                diamond(cx, cy, h * 0.75f, h, c);
                diamond(cx, cy, h * 0.35f, h * 0.5f, a(0x000000, 110));
                break;
            }
            case "eye":
                ring(cx - h, cy - h * 0.6f, cx + h, cy + h * 0.6f, h * 0.6f, w, c);
                circle(cx, cy, h * 0.32f, c);
                break;
            case "hud":
                ring(cx - h, cy - h * 0.8f, cx + h, cy + h * 0.8f, h * 0.25f, w, c);
                rect(cx - h * 0.6f, cy - h * 0.4f, cx - h * 0.05f, cy - h * 0.4f + w, c);
                rect(cx - h * 0.6f, cy + h * 0.25f, cx + h * 0.4f, cy + h * 0.25f + w, c);
                break;
            case "bolt": {
                VertexConsumer vc = buf(RenderLayer.getGui());
                Matrix4f m = m();
                tri(vc, m, cx + h * 0.2f, cy - h, cx - h * 0.6f, cy + h * 0.15f, cx + h * 0.05f, cy + h * 0.15f, c);
                tri(vc, m, cx - h * 0.2f, cy + h, cx + h * 0.6f, cy - h * 0.15f, cx - h * 0.05f, cy - h * 0.15f, c);
                break;
            }
            case "gear":
                ring(cx - h * 0.75f, cy - h * 0.75f, cx + h * 0.75f, cy + h * 0.75f, h, w * 1.6f, c);
                for (int i = 0; i < 4; i++) {
                    float ax = (i % 2 == 0) ? 1 : 0, ay = 1 - ax, sg = i < 2 ? 1 : -1;
                    float px = cx + ax * sg * h * 0.85f, py = cy + ay * sg * h * 0.85f;
                    rect(px - w * 1.1f, py - w * 1.1f, px + w * 1.1f, py + w * 1.1f, c);
                }
                circle(cx, cy, h * 0.22f, c);
                break;
            case "search":
                ring(cx - h, cy - h, cx + h * 0.3f, cy + h * 0.3f, h, w, c);
                for (int i = 0; i < 4; i++) { float o = h * 0.3f + i * h * 0.15f; rect(cx + o - w * 0.6f, cy + o - w * 0.6f, cx + o + w * 0.6f, cy + o + w * 0.6f, c); }
                break;
            case "close":
                for (int i = -4; i <= 4; i++) { float o = i * h / 5f; rect(cx + o - w / 2, cy + o - w / 2, cx + o + w / 2, cy + o + w / 2, c); rect(cx + o - w / 2, cy - o - w / 2, cx + o + w / 2, cy - o + w / 2, c); }
                break;
            case "move":
                rect(cx - h, cy - w / 2, cx + h, cy + w / 2, c);
                rect(cx - w / 2, cy - h, cx + w / 2, cy + h, c);
                circle(cx, cy, w * 1.4f, c);
                break;
            default:
                circle(cx, cy, h * 0.5f, c);
        }
    }
    public static void diamond(float cx, float cy, float hw, float hh, int c) {
        VertexConsumer vc = buf(RenderLayer.getGui());
        Matrix4f m = m();
        vc.vertex(m, cx, cy - hh, 0).color(c);
        vc.vertex(m, cx - hw, cy, 0).color(c);
        vc.vertex(m, cx, cy + hh, 0).color(c);
        vc.vertex(m, cx + hw, cy, 0).color(c);
    }
    private static void tri(VertexConsumer vc, Matrix4f m, float x1, float y1, float x2, float y2, float x3, float y3, int c) {
        // degenerate quad = triangle; wind counter-clockwise
        float cr = (x2 - x1) * (y3 - y1) - (y2 - y1) * (x3 - x1);
        if (cr > 0) { float tx = x2, ty = y2; x2 = x3; y2 = y3; x3 = tx; y3 = ty; }
        vc.vertex(m, x1, y1, 0).color(c);
        vc.vertex(m, x2, y2, 0).color(c);
        vc.vertex(m, x3, y3, 0).color(c);
        vc.vertex(m, x3, y3, 0).color(c);
    }

    private R() {}
}
