package gg.xx.crystal.gui;

import gg.xx.crystal.config.Config;
import gg.xx.crystal.hud.HudEditor;
import gg.xx.crystal.module.Category;
import gg.xx.crystal.module.Module;
import gg.xx.crystal.module.Modules;
import gg.xx.crystal.module.Setting;
import gg.xx.crystal.render.R;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.InputUtil;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleConsumer;

/** The XX Crystal menu: frosted glass over the blurred game. Immediate-mode: widgets are rebuilt every frame. */
public class Menu extends Screen {
    private static Category cat = Category.CRYSTAL;
    private static Module detail;
    private String search = "";
    private boolean searchFocus;
    private Module binding;
    private float scroll, scrollTarget, maxScroll;
    private final long opened = System.currentTimeMillis();
    private final List<Hit> hits = new ArrayList<>();
    private Hit slider;
    private int mx, my;
    private float k = 1;
    /** Whole menu is laid out in a virtual space of at least 624x384 and scaled down to fit small GUI scales. */
    private float k() { return Math.min(1f, Math.min(width / 624f, height / 384f)); }
    private float cx1, cy1, cx2, cy2; // content clip

    private record Hit(float x1, float y1, float x2, float y2, Runnable left, Runnable right, DoubleConsumer drag) {
        boolean in(double x, double y) { return x >= x1 && x < x2 && y >= y1 && y < y2; }
    }

    public Menu() { super(Text.literal("XX Crystal")); }
    @Override public boolean shouldPause() { return false; }

    private static int A() { return Modules.accent(); }
    private static int A2() { return Modules.accent2(); }
    private static final int WHITE = 0xFFF4F4FA, DIM = 0xFF9A9AB2, FAINT = 0xFF6A6A80;

    private void hit(float x1, float y1, float x2, float y2, Runnable l) { hits.add(new Hit(x1, y1, x2, y2, l, null, null)); }
    private void hit(float x1, float y1, float x2, float y2, Runnable l, Runnable r) { hits.add(new Hit(x1, y1, x2, y2, l, r, null)); }
    private boolean hover(float x1, float y1, float x2, float y2) { return mx >= x1 && mx < x2 && my >= y1 && my < y2; }
    private boolean hoverC(float x1, float y1, float x2, float y2) { return hover(x1, y1, x2, y2) && hover(cx1, cy1, cx2, cy2); }
    private static void click() { MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK.value(), 1.8f, 0.2f)); }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta); // vanilla blurred background
        R.bind(ctx);
        k = k();
        mx = (int) (mouseX / k); my = (int) (mouseY / k);
        hits.clear();
        float t = Math.min(1, (System.currentTimeMillis() - opened) / 220f);
        float e = 1 - (1 - t) * (1 - t) * (1 - t);
        float sw = width / k, sh = height / k;
        R.push();
        R.scale(k);

        // tint + accent ambience
        R.rect(0, 0, sw, sh, R.a(0x05050A, (int) (110 * e)));
        R.blob(sw * 0.18f, sh * 0.2f, sh * 0.7f, R.a(A(), (int) (26 * e)));
        R.blob(sw * 0.85f, sh * 0.9f, sh * 0.7f, R.a(A2(), (int) (20 * e)));

        float pw = Math.min(600, sw - 24), ph = Math.min(360, sh - 24);
        float px = (sw - pw) / 2, py = (sh - ph) / 2 + (1 - e) * 10;
        R.push();
        float s = 0.97f + 0.03f * e;
        R.translate(sw / 2, sh / 2); R.scale(s); R.translate(-sw / 2, -sh / 2);

        // main glass panel
        R.glow(px, py, px + pw, py + ph, 12, 22, R.a(A(), (int) (40 * e)));
        R.glow(px, py, px + pw, py + ph, 12, 8, R.a(0x000000, (int) (120 * e)));
        R.roundV(px, py, px + pw, py + ph, 12, R.a(0x161624, (int) (175 * e)), R.a(0x0A0A12, (int) (200 * e)));
        R.ringV(px, py, px + pw, py + ph, 12, 1, R.a(0xFFFFFF, (int) (46 * e)), R.a(0xFFFFFF, (int) (12 * e)));
        // sheen
        R.roundV(px + 1, py + 1, px + pw - 1, py + 40, 11, R.a(0xFFFFFF, (int) (10 * e)), 0x00FFFFFF);

        sidebar(px, py, 124, ph);
        content(px + 124, py, pw - 124, ph);
        R.pop();
        R.pop();

        scroll += (scrollTarget - scroll) * Math.min(1, delta * 0.5f + 0.25f);
        if (slider != null && slider.drag != null) {
            double f = (mx - slider.x1) / (slider.x2 - slider.x1);
            slider.drag.accept(Math.max(0, Math.min(1, f)));
        }
    }

    // ------------------------------------------------------------------ sidebar
    private void sidebar(float x, float y, float w, float h) {
        R.rect(x + w - 0.5f, y + 12, x + w + 0.5f, y + h - 12, 0x14FFFFFF);
        // logo
        float lx = x + 18, ly = y + 22;
        R.blob(lx, ly, 14, R.a(A(), 110));
        R.diamond(lx, ly, 5.5f, 8.5f, A());
        R.diamond(lx, ly - 1.5f, 2.5f, 4f, 0xA0FFFFFF);
        R.text("XX", x + 30, y + 13, A2(), 13, true);
        R.text("CRYSTAL", x + 30 + R.width("XX", 13, true) + 3, y + 17, WHITE, 8, true);
        R.text("crystal pvp client", x + 31, y + 28, FAINT, 6.5f, false);

        float by = y + 50;
        for (Category c : Category.values()) {
            boolean act = c == cat && search.isEmpty();
            boolean hv = hover(x + 8, by, x + w - 8, by + 24);
            if (act) {
                R.glow(x + 8, by, x + w - 8, by + 24, 7, 8, R.a(A(), 50));
                R.hgradRound(x + 8, by, x + w - 8, by + 24, 7, R.a(A(), 90), R.a(A2(), 40));
                R.ring(x + 8, by, x + w - 8, by + 24, 7, 1, R.a(A(), 150));
            } else if (hv) R.round(x + 8, by, x + w - 8, by + 24, 7, 0x12FFFFFF);
            R.icon(c.icon, x + 22, by + 12, 10, act ? WHITE : hv ? 0xFFD0D0E0 : DIM);
            R.text(c.label, x + 34, by + 8, act ? WHITE : hv ? 0xFFD0D0E0 : DIM, 8, act);
            final Category cc = c;
            hit(x + 8, by, x + w - 8, by + 24, () -> { cat = cc; detail = null; search = ""; scrollTarget = scroll = 0; click(); });
            by += 28;
        }

        // HUD editor
        float ey = y + h - 52;
        boolean hv = hover(x + 10, ey, x + w - 10, ey + 22);
        R.round(x + 10, ey, x + w - 10, ey + 22, 11, hv ? R.a(A(), 255) : R.a(A(), 40));
        R.ring(x + 10, ey, x + w - 10, ey + 22, 11, 1, R.a(A(), 200));
        R.icon("move", x + 24, ey + 11, 8, hv ? 0xFF0A0A0F : WHITE);
        R.text("Edit HUD", x + 34, ey + 7, hv ? 0xFF0A0A0F : WHITE, 8, true);
        hit(x + 10, ey, x + w - 10, ey + 22, () -> { click(); client.setScreen(new HudEditor(this)); });
        R.text("by @unsentlove.", x + 14, y + h - 21, FAINT, 6.5f, false);
        R.text("Right Shift to open", x + 14, y + h - 13, FAINT, 6.5f, false);
    }

    // ------------------------------------------------------------------ content
    private void content(float x, float y, float w, float h) {
        float pad = 14;
        // header
        String title = !search.isEmpty() ? "Search" : detail != null ? detail.name : cat.label;
        if (detail != null && search.isEmpty()) {
            boolean hv = hover(x + pad, y + 13, x + pad + 18, y + 31);
            R.round(x + pad, y + 13, x + pad + 18, y + 31, 6, hv ? 0x26FFFFFF : 0x12FFFFFF);
            R.center("‹", x + pad + 9, y + 15, WHITE, 12, true);
            hit(x + pad, y + 13, x + pad + 18, y + 31, () -> { detail = null; scrollTarget = scroll = 0; click(); });
            R.text(title, x + pad + 26, y + 16, WHITE, 13, true);
        } else {
            R.text(title, x + pad, y + 16, WHITE, 13, true);
            long n = Modules.ALL.stream().filter(m -> m.category == cat).count();
            if (search.isEmpty()) R.text(n + (n == 1 ? " module" : " modules"), x + pad + R.width(title, 13, true) + 8, y + 20.5f, FAINT, 7, false);
        }
        // search
        float sw = 130, sx = x + w - pad - sw, sy = y + 13;
        boolean shv = hover(sx, sy, sx + sw, sy + 18);
        R.round(sx, sy, sx + sw, sy + 18, 9, searchFocus ? 0x22FFFFFF : shv ? 0x1AFFFFFF : 0x10FFFFFF);
        R.ring(sx, sy, sx + sw, sy + 18, 9, 1, searchFocus ? R.a(A(), 200) : 0x22FFFFFF);
        R.icon("search", sx + 11, sy + 9, 7, searchFocus ? A() : DIM);
        boolean caret = searchFocus && (System.currentTimeMillis() / 500) % 2 == 0;
        R.text(search.isEmpty() && !searchFocus ? "Search modules" : search + (caret ? "|" : ""), sx + 20, sy + 5.5f, search.isEmpty() && !searchFocus ? FAINT : WHITE, 7.5f, false);
        hit(sx, sy, sx + sw, sy + 18, () -> searchFocus = true);

        cx1 = x + 4; cy1 = y + 40; cx2 = x + w - 4; cy2 = y + h - 6;
        R.scissor(cx1, cy1, cx2, cy2);
        float top = cy1 + 4 - scroll, bottom;
        if (!search.isEmpty()) bottom = cards(x + pad, top, w - pad * 2, Modules.ALL.stream().filter(m -> (m.name + " " + m.description).toLowerCase().contains(search.toLowerCase())).toList());
        else if (detail != null) bottom = details(x + pad, top, w - pad * 2, detail);
        else {
            bottom = cards(x + pad, top, w - pad * 2, Modules.ALL.stream().filter(m -> m.category == cat).toList());
            if (cat == Category.PERFORMANCE) bottom = gameOptions(x + pad, bottom + 8, w - pad * 2);
            if (cat == Category.CLIENT) bottom = clientExtras(x + pad, bottom + 8, w - pad * 2);
        }
        R.noScissor();
        maxScroll = Math.max(0, bottom + scroll - cy2 + 8);
        scrollTarget = Math.max(0, Math.min(maxScroll, scrollTarget));
        // fades at the clip edges
        R.vgrad(cx1, cy1, cx2, cy1 + 8, 0x200A0A12, 0x000A0A12);
        if (maxScroll > 0) {
            float track = cy2 - cy1 - 8, thumb = Math.max(20, track * (cy2 - cy1) / (cy2 - cy1 + maxScroll));
            float ty = cy1 + 4 + (track - thumb) * (scroll / maxScroll);
            R.pill(cx2 - 3, ty, cx2 - 1, ty + thumb, 0x40FFFFFF);
        }
    }

    private List<String> wrap(String s, float max, float size) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : s.split(" ")) {
            String tryL = line.length() == 0 ? word : line + " " + word;
            if (R.width(tryL, size, false) > max && line.length() > 0) { out.add(line.toString()); line = new StringBuilder(word); }
            else line = new StringBuilder(tryL);
        }
        if (line.length() > 0) out.add(line.toString());
        return out;
    }

    private float cards(float x, float y, float w, List<Module> mods) {
        int cols = w >= 360 ? 2 : 1;
        float gap = 8, cw = (w - gap * (cols - 1)) / cols, ch = 58;
        int i = 0;
        for (Module m : mods) {
            float cx = x + (i % cols) * (cw + gap), cy = y + (i / cols) * (ch + gap);
            i++;
            if (cy > cy2 || cy + ch < cy1) continue;
            boolean hv = hoverC(cx, cy, cx + cw, cy + ch);
            m.anim += ((m.on() ? 1 : 0) - m.anim) * 0.25f;
            float a = m.anim;
            if (a > 0.02f) R.glow(cx, cy, cx + cw, cy + ch, 8, 7, R.a(A(), (int) (38 * a)));
            R.roundV(cx, cy, cx + cw, cy + ch, 8, R.mix(hv ? 0x30FFFFFF : 0x1CFFFFFF, R.a(A(), 60), a * 0.6f), R.mix(hv ? 0x1AFFFFFF : 0x0CFFFFFF, R.a(A2(), 22), a * 0.6f));
            R.ringV(cx, cy, cx + cw, cy + ch, 8, 1, R.mix(0x30FFFFFF, R.a(A(), 200), a), R.mix(0x10FFFFFF, R.a(A(), 70), a));
            R.text(R.clip(m.name, cw - 60, 9, true), cx + 10, cy + 9, WHITE, 9, true);
            List<String> d = wrap(m.description, cw - 20, 7);
            for (int k = 0; k < Math.min(2, d.size()); k++) {
                String ln = d.get(k);
                if (k == 1 && d.size() > 2) ln = R.clip(ln + " …", cw - 20, 7, false);
                R.text(ln, cx + 10, cy + 23 + k * 9, DIM, 7, false);
            }
            toggle(cx + cw - 32, cy + 9, a);
            if (!m.settings.isEmpty() || m.category == Category.HUD) {
                String st = m.settings.isEmpty() ? "Position in HUD editor" : m.settings.size() + " settings  ›";
                float stw = R.width(st, 6.5f, true);
                boolean shv = hoverC(cx + cw - stw - 18, cy + ch - 15, cx + cw, cy + ch);
                R.text(st, cx + cw - stw - 10, cy + ch - 12, shv ? A() : FAINT, 6.5f, true);
                if (!m.settings.isEmpty()) hit(cx + cw - stw - 18, cy + ch - 15, cx + cw, cy + ch, () -> openDetail(m));
                else hit(cx + cw - stw - 18, cy + ch - 15, cx + cw, cy + ch, () -> { click(); client.setScreen(new HudEditor(this)); });
            }
            if (m.key >= 0) {
                String kn = keyName(m.key);
                R.text("[" + kn + "]", cx + 10, cy + ch - 12, FAINT, 6.5f, true);
            }
            hit(cx, cy, cx + cw, cy + ch, () -> { m.toggle(); click(); Config.markDirty(); }, () -> openDetail(m));
        }
        int rows = (mods.size() + cols - 1) / cols;
        if (mods.isEmpty()) { R.text("Nothing found.", x, y + 6, DIM, 8, false); return y + 20; }
        return y + rows * (ch + gap) - gap;
    }

    private void openDetail(Module m) { detail = m; search = ""; searchFocus = false; cat = m.category; scrollTarget = scroll = 0; click(); }

    private void toggle(float x, float y, float a) {
        float w = 22, h = 12;
        R.pill(x, y, x + w, y + h, R.mix(0x26FFFFFF, A(), a));
        if (a > 0.05f) R.glow(x, y, x + w, y + h, 6, 5, R.a(A(), (int) (70 * a)));
        float k = x + 2 + (w - h) * a;
        R.circle(k + (h - 4) / 2, y + h / 2, (h - 4) / 2, R.mix(0xFFB8B8C8, 0xFFFFFFFF, a));
    }

    private float details(float x, float y, float w, Module m) {
        List<String> d = wrap(m.description, w, 8);
        for (String ln : d) { R.text(ln, x, y, DIM, 8, false); y += 11; }
        y += 6;
        // enable row
        row(x, y, w, "Enabled", null);
        m.anim += ((m.on() ? 1 : 0) - m.anim) * 0.25f;
        toggle(x + w - 32, y + 7, m.anim);
        hit(x, y, x + w, y + 26, () -> { m.toggle(); click(); Config.markDirty(); });
        y += 30;
        // keybind
        row(x, y, w, "Toggle key", null);
        String kn = binding == m ? "Press a key…" : m.key < 0 ? "None" : keyName(m.key);
        float kw = R.width(kn, 7.5f, true) + 16;
        R.round(x + w - kw - 10, y + 6, x + w - 10, y + 20, 7, binding == m ? R.a(A(), 120) : 0x18FFFFFF);
        R.center(kn, x + w - 10 - kw / 2, y + 9.5f, WHITE, 7.5f, true);
        hit(x, y, x + w, y + 26, () -> { binding = m; click(); }, () -> { m.key = -1; binding = null; Config.markDirty(); });
        y += 30;
        for (Setting<?> s : m.settings) { y = setting(x, y, w, s); }
        return y;
    }

    private void row(float x, float y, float w, String label, String sub) {
        boolean hv = hoverC(x, y, x + w, y + 26);
        R.round(x, y, x + w, y + 26, 7, hv ? 0x1EFFFFFF : 0x10FFFFFF);
        R.ring(x, y, x + w, y + 26, 7, 1, 0x12FFFFFF);
        R.text(label, x + 10, y + 9, WHITE, 8, false);
    }

    private float setting(float x, float y, float w, Setting<?> s) {
        if (s instanceof Setting.Bool b) {
            row(x, y, w, s.label, null);
            toggle(x + w - 32, y + 7, b.get() ? 1 : 0);
            hit(x, y, x + w, y + 26, () -> { b.set(!b.get()); click(); Config.markDirty(); });
        } else if (s instanceof Setting.Num n) {
            row(x, y, w, s.label, null);
            String v = n.display();
            R.right(v, x + w - 10, y + 9, A(), 8, true);
            float sx1 = x + w * 0.42f, sx2 = x + w - 20 - R.width("0000000", 8, true), sy = y + 13;
            float f = (float) ((n.get() - n.min) / (n.max - n.min));
            R.pill(sx1, sy - 1.5f, sx2, sy + 1.5f, 0x26FFFFFF);
            R.hgradRound(sx1, sy - 1.5f, sx1 + (sx2 - sx1) * f, sy + 1.5f, 1.5f, A(), A2());
            float kx = sx1 + (sx2 - sx1) * f;
            R.glow(kx - 4, sy - 4, kx + 4, sy + 4, 4, 4, R.a(A(), 90));
            R.circle(kx, sy, 4, WHITE);
            hits.add(new Hit(sx1 - 6, y, sx2 + 6, y + 26, null, () -> { n.set(n.def()); Config.markDirty(); }, fr -> { n.set(n.min + fr * (n.max - n.min)); Config.markDirty(); }));
            // the hit rect is used for dragging; correct the drag range to the bar itself
            Hit last = hits.remove(hits.size() - 1);
            hits.add(new Hit(sx1, last.y1, sx2, last.y2, null, last.right, last.drag));
        } else if (s instanceof Setting.Mode md) {
            row(x, y, w, s.label, null);
            String v = cap(md.get());
            float vw = R.width(v, 7.5f, true) + 30;
            R.round(x + w - vw - 10, y + 6, x + w - 10, y + 20, 7, 0x18FFFFFF);
            R.text("‹", x + w - vw - 4, y + 8.5f, DIM, 8, true);
            R.text("›", x + w - 18, y + 8.5f, DIM, 8, true);
            R.center(v, x + w - 10 - vw / 2, y + 9.5f, WHITE, 7.5f, true);
            hit(x, y, x + w, y + 26, () -> { md.cycle(1); click(); Config.markDirty(); }, () -> { md.cycle(-1); click(); Config.markDirty(); });
        } else if (s instanceof Setting.Color c) {
            row(x, y, w, s.label, null);
            float sx = x + w - 10 - Setting.Color.PALETTE.length * 14;
            for (int k = 0; k < Setting.Color.PALETTE.length; k++) {
                int col = Setting.Color.PALETTE[k];
                float px = sx + k * 14 + 5, py = y + 13;
                boolean sel = c.get() == col;
                if (sel) R.circle(px, py, 6.5f, 0xFFFFFFFF);
                R.circle(px, py, 5, col);
                hit(px - 6, y, px + 7, y + 26, () -> { c.set(col); click(); Config.markDirty(); });
            }
        } else if (s instanceof Setting.Action a) {
            boolean hv = hoverC(x, y, x + w, y + 26);
            R.round(x, y, x + w, y + 26, 7, hv ? R.a(A(), 230) : R.a(A(), 60));
            R.ring(x, y, x + w, y + 26, 7, 1, R.a(A(), 200));
            R.center(s.label, x + w / 2, y + 9, hv ? 0xFF0A0A0F : WHITE, 8, true);
            hit(x, y, x + w, y + 26, () -> { a.get().run(); click(); });
        }
        return y + 30;
    }

    private float gameOptions(float x, float y, float w) {
        R.text("GAME SETTINGS", x, y + 4, FAINT, 7, true);
        // preset button
        String pl = "Apply CPvP preset";
        float pw = R.width(pl, 7.5f, true) + 24, bx = x + w - pw;
        boolean hv = hoverC(bx, y, bx + pw, y + 16);
        R.glow(bx, y, bx + pw, y + 16, 8, 6, R.a(A(), hv ? 90 : 40));
        R.round(bx, y, bx + pw, y + 16, 8, hv ? A() : R.a(A(), 200));
        R.icon("bolt", bx + 10, y + 8, 8, 0xFF0A0A0F);
        R.text(pl, bx + 17, y + 4.5f, 0xFF0A0A0F, 7.5f, true);
        hit(bx, y, bx + pw, y + 16, () -> { GameOpts.cpvpPreset(); click(); });
        String sl = "Sodium video settings";
        float sw2 = R.width(sl, 7.5f, true) + 16, sx = bx - sw2 - 6;
        boolean shv = hoverC(sx, y, sx + sw2, y + 16);
        R.round(sx, y, sx + sw2, y + 16, 8, shv ? 0x30FFFFFF : 0x16FFFFFF);
        R.ring(sx, y, sx + sw2, y + 16, 8, 1, 0x30FFFFFF);
        R.text(sl, sx + 8, y + 4.5f, WHITE, 7.5f, true);
        hit(sx, y, sx + sw2, y + 16, () -> { click(); GameOpts.save(); client.setScreen(new net.minecraft.client.gui.screen.option.VideoOptionsScreen(this, client, client.options)); });
        y += 22;
        String group = "";
        int cols = w >= 360 ? 2 : 1;
        float gap = 8, cw = (w - gap * (cols - 1)) / cols;
        int i = 0;
        for (GameOpts.Opt o : GameOpts.ALL) {
            if (!o.group.equals(group)) {
                if (i % cols != 0) { y += 30; i = 0; }
                group = o.group;
                R.text(group, x + 2, y + 3, A(), 7.5f, true);
                y += 14;
            }
            float ox = x + (i % cols) * (cw + gap), oy = y;
            optRow(ox, oy, cw, o);
            i++;
            if (i % cols == 0) y += 30;
        }
        if (i % cols != 0) y += 30;
        return y;
    }

    private void optRow(float x, float y, float w, GameOpts.Opt o) {
        row(x, y, w, o.label, null);
        if (o instanceof GameOpts.Choice<?> c && c.isBool()) {
            toggle(x + w - 32, y + 7, c.isOn() ? 1 : 0);
            hit(x, y, x + w, y + 26, () -> { c.cycle(1); click(); });
        } else if (o instanceof GameOpts.Choice<?> c) {
            String v = c.display();
            float vw = R.width(v, 7.5f, true) + 30;
            R.round(x + w - vw - 10, y + 6, x + w - 10, y + 20, 7, 0x18FFFFFF);
            R.text("‹", x + w - vw - 4, y + 8.5f, DIM, 8, true);
            R.text("›", x + w - 18, y + 8.5f, DIM, 8, true);
            R.center(v, x + w - 10 - vw / 2, y + 9.5f, WHITE, 7.5f, true);
            hit(x, y, x + w, y + 26, () -> { c.cycle(1); click(); }, () -> { c.cycle(-1); click(); });
        } else if (o instanceof GameOpts.Num n) {
            String v = n.display();
            float lw = R.width(o.label, 8, false);
            R.right(v, x + w - 10, y + 9, A(), 7.5f, true);
            float sx1 = x + 16 + lw, sx2 = x + w - 18 - Math.max(R.width(v, 7.5f, true), 28), sy = y + 13;
            if (sx2 - sx1 < 30) return;
            float f = (float) ((n.value() - n.min) / (n.max - n.min));
            R.pill(sx1, sy - 1.5f, sx2, sy + 1.5f, 0x26FFFFFF);
            R.hgradRound(sx1, sy - 1.5f, sx1 + (sx2 - sx1) * f, sy + 1.5f, 1.5f, A(), A2());
            R.circle(sx1 + (sx2 - sx1) * f, sy, 3.5f, WHITE);
            hits.add(new Hit(sx1, y, sx2, y + 26, null, null, fr -> n.set(n.min + fr * (n.max - n.min))));
        }
    }

    private float clientExtras(float x, float y, float w) {
        R.text("ABOUT", x, y + 4, FAINT, 7, true);
        y += 16;
        R.round(x, y, x + w, y + 58, 8, 0x10FFFFFF);
        R.ring(x, y, x + w, y + 58, 8, 1, 0x12FFFFFF);
        R.text("XX Crystal 1.0", x + 10, y + 9, WHITE, 9, true);
        R.text("Visual, HUD and performance client for crystal PvP. No automation: every", x + 10, y + 23, DIM, 7, false);
        R.text("feature is display-only or latency-hiding, the same as allowed optimizer mods.", x + 10, y + 32, DIM, 7, false);
        R.text("Made by @unsentlove. on Discord", x + 10, y + 44, A(), 7, true);
        return y + 58;
    }

    private static String cap(String s) { return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1).replace('-', ' '); }
    private static String keyName(int key) { return InputUtil.fromKeyCode(key, 0).getLocalizedText().getString().toUpperCase(); }

    // ------------------------------------------------------------------ input
    @Override
    public boolean mouseClicked(double x, double y, int button) {
        x /= k; y /= k;
        boolean wasFocus = searchFocus;
        searchFocus = false;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (!h.in(x, y)) continue;
            boolean inClip = x >= cx1 && x < cx2 && y >= cy1 && y < cy2;
            // content widgets only respond inside the scroll clip
            if (h.y1 >= cy1 - 1 && h.x1 >= cx1 && !inClip) continue;
            if (button == 0 && h.drag != null) { slider = h; return true; }
            if (button == 0 && h.left != null) { h.left.run(); return true; }
            if (button == 1 && h.right != null) { h.right.run(); return true; }
        }
        if (wasFocus && button == 0) return true;
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (slider != null) { slider = null; Config.markDirty(); GameOpts.save(); }
        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double h, double v) {
        scrollTarget = Math.max(0, Math.min(maxScroll, scrollTarget - (float) v * 28));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (binding != null) {
            binding.key = key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_BACKSPACE ? -1 : key;
            binding = null;
            Config.markDirty();
            return true;
        }
        if (searchFocus) {
            if (key == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) { search = search.substring(0, search.length() - 1); scrollTarget = 0; return true; }
            if (key == GLFW.GLFW_KEY_ESCAPE) { searchFocus = false; search = ""; return true; }
            if (key == GLFW.GLFW_KEY_ENTER) { searchFocus = false; return true; }
            if (key != GLFW.GLFW_KEY_RIGHT_SHIFT) return true;
        }
        if (key == GLFW.GLFW_KEY_RIGHT_SHIFT || key == GLFW.GLFW_KEY_ESCAPE) {
            if (detail != null && key == GLFW.GLFW_KEY_ESCAPE) { detail = null; scrollTarget = scroll = 0; return true; }
            close();
            return true;
        }
        if (key == GLFW.GLFW_KEY_F && (mods & GLFW.GLFW_MOD_CONTROL) != 0) { searchFocus = true; return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean charTyped(char c, int mods) {
        if (!searchFocus && Character.isLetterOrDigit(c) && binding == null) searchFocus = true;
        if (searchFocus && c >= ' ' && search.length() < 24) { search += c; scrollTarget = scroll = 0; return true; }
        return false;
    }

    @Override
    public void removed() { Config.save(); GameOpts.save(); }
}
