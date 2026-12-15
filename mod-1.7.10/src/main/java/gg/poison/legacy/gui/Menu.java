package gg.poison.legacy.gui;

import gg.poison.legacy.cosmetics.Catalog;
import gg.poison.legacy.module.Category;
import gg.poison.legacy.module.Module;
import gg.poison.legacy.module.Modules;
import gg.poison.legacy.module.Setting;
import gg.poison.legacy.music.MusicPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * XX Client menu. One big centred window, full black with glowing theme accents: Mods, Locker,
 * Themes, Music and Settings tabs. Version independent: draws through Ui, reads the shared
 * Module / Setting / Catalog model. Coordinates are virtual GUI units.
 */
public final class Menu {
    public static final String NAME = "XX CLIENT", CREDIT = "@unsentlove.";
    private static final String[] TABS = { "Mods", "Locker", "Themes", "Music", "Settings" };
    private static int tab, lockerSlot;
    private static Category filter;
    private static float playerYaw = 200;

    private final Ui ui;
    private final long opened = System.currentTimeMillis();
    private long tabChanged = System.currentTimeMillis();
    private String search = "";
    private Module page; // module settings page
    private boolean binding;
    private Setting.Num slider;
    private float sliderX, sliderW;
    private float scroll, scrollTarget, maxScroll;
    private boolean draggingPlayer;
    private float lastMx;
    private final Map<Object, Float> hover = new HashMap<Object, Float>();
    private final List<Hit> hits = new ArrayList<Hit>();
    private int mx, my;
    private float vw, vh;
    private int a1, a2; // theme colours this frame
    private float fade = 1;

    private interface Act { void run(int button); }
    private static final class Hit { final float x1, y1, x2, y2; final Act act; Hit(float a, float b, float c, float d, Act e) { x1 = a; y1 = b; x2 = c; y2 = d; act = e; } }

    public Menu(Ui ui) { this.ui = ui; }

    // ------------------------------------------------------------------ colours
    private static final int BG = 0xFA050507, PANEL = 0xFF0A0A0E, CARD = 0xFF101016, CARD_HI = 0xFF16161F, LINE = 0x14FFFFFF;
    private static final int TEXT = 0xFFF4F4F8, MUTED = 0xFF8A8A99, DIM = 0xFF5A5A66;
    private static int al(int c, float a) { return (Math.max(0, Math.min(255, (int) ((c >>> 24) * a))) << 24) | (c & 0xFFFFFF); }
    private static int a(int c, int alpha) { return (Math.max(0, Math.min(255, alpha)) << 24) | (c & 0xFFFFFF); }
    private static int mix(int x, int y, float t) { return gg.poison.legacy.cosmetics.Pen.mix(x, y, t); }

    private float anim(Object key, boolean on, float speed) {
        Float v = hover.get(key);
        float cur = v == null ? 0 : v;
        cur += ((on ? 1 : 0) - cur) * Math.min(1, speed);
        hover.put(key, cur);
        return cur;
    }
    private boolean in(float x1, float y1, float x2, float y2) { return mx >= x1 && mx < x2 && my >= y1 && my < y2; }
    private void hit(float x1, float y1, float x2, float y2, Act a) { hits.add(new Hit(x1, y1, x2, y2, a)); }

    // ------------------------------------------------------------------ frame
    public void render(float vw, float vh, int mouseX, int mouseY) {
        this.vw = vw; this.vh = vh; mx = mouseX; my = mouseY;
        hits.clear();
        int[] pr = Palette.pair(Modules.THEME_MODE.get());
        a1 = pr[0]; a2 = pr[1];
        float open = Math.min(1f, (System.currentTimeMillis() - opened) / 260f);
        float e = 1 - (float) Math.pow(1 - open, 3);
        fade = e;
        scroll += (scrollTarget - scroll) * 0.35f;

        ui.rect(0, 0, vw, vh, a(0x000000, (int) (170 * e)));
        float W = Math.min(vw - 30, 720), H = Math.min(vh - 30, 420);
        float x = (vw - W) / 2, y = (vh - H) / 2 + (1 - e) * 16;
        // window
        ui.glow(x, y, x + W, y + H, 12, 26, a(a1, (int) (60 * e)));
        ui.glow(x, y, x + W, y + H, 12, 8, a(a2, (int) (45 * e)));
        ui.round(x, y, x + W, y + H, 12, al(BG, e));
        ui.round(x + 0.5f, y + 0.5f, x + W - 0.5f, y + 1.5f, 1, a(a1, (int) (120 * e)));
        ui.hgrad(x + 12, y, x + W - 12, y + 1.2f, a(a1, (int) (200 * e)), a(a2, (int) (200 * e)));

        // sidebar
        float sw = 128;
        ui.round(x + 6, y + 6, x + sw, y + H - 6, 9, al(PANEL, e));
        logo(x + 6, y + 6, sw - 6);
        float ty = y + 62;
        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            boolean sel = tab == i, hv = in(x + 12, ty, x + sw - 6, ty + 24);
            float h = anim("tab" + i, sel || hv, 0.3f);
            if (sel) {
                ui.glow(x + 12, ty, x + sw - 6, ty + 24, 7, 7, a(a1, 60));
                ui.round(x + 12, ty, x + sw - 6, ty + 24, 7, a(mix(a1, 0xFF000000, 0.75f), 255));
                ui.round(x + 12, ty + 6, x + 14.5f, ty + 18, 1.2f, a1);
            } else if (h > 0.01f) ui.round(x + 12, ty, x + sw - 6, ty + 24, 7, a(0xFFFFFF, (int) (14 * h)));
            icon(TABS[i], x + 22, ty + 12, sel ? a1 : mix(MUTED, TEXT, h));
            ui.text(TABS[i], x + 36, ty + 7.5f, sel ? TEXT : mix(MUTED, TEXT, h), 8.5f, sel);
            hit(x + 12, ty, x + sw - 6, ty + 24, b -> { if (tab != idx) { tab = idx; page = null; scrollTarget = scroll = 0; tabChanged = System.currentTimeMillis(); ui.sound(); } });
            ty += 28;
        }
        // sidebar footer: now playing + credit
        float fy = y + H - 52;
        if (MusicPlayer.current() != null) {
            ui.round(x + 12, fy, x + sw - 6, fy + 26, 7, CARD);
            eq(x + 18, fy + 19, 14, 10);
            ui.text(ui.clip(MusicPlayer.current(), sw - 46, 6.5f, true), x + 36, fy + 5, TEXT, 6.5f, true);
            ui.text(ui.clip(MusicPlayer.artist(), sw - 46, 6f, false), x + 36, fy + 14.5f, MUTED, 6f, false);
            hit(x + 12, fy, x + sw - 6, fy + 26, b -> { tab = 3; page = null; });
        }
        ui.text("by " + CREDIT, x + 14, y + H - 20, DIM, 6f, false);
        ui.text(ui.version(), x + sw - 6 - ui.width(ui.version(), 6f, false) - 4, y + H - 20, DIM, 6f, false);

        // content
        float cx = x + sw + 12, cy = y + 12, cw = W - sw - 24, ch = H - 24;
        float te = Math.min(1f, (System.currentTimeMillis() - tabChanged) / 200f);
        float slide = (1 - (1 - (float) Math.pow(1 - te, 3))) * 10;
        switch (tab) {
            case 0: if (page != null) modulePage(cx, cy + slide, cw, ch); else mods(cx, cy + slide, cw, ch); break;
            case 1: locker(cx, cy + slide, cw, ch); break;
            case 2: themes(cx, cy + slide, cw, ch); break;
            case 3: music(cx, cy + slide, cw, ch); break;
            default: settings(cx, cy + slide, cw, ch); break;
        }
        // close button
        boolean ch2 = in(x + W - 26, y + 8, x + W - 10, y + 24);
        ui.round(x + W - 26, y + 8, x + W - 10, y + 24, 5, ch2 ? a(0xFF3B4E, 200) : a(0xFFFFFF, 14));
        ui.center("×", x + W - 18, y + 10.5f, TEXT, 9, true);
        hit(x + W - 26, y + 8, x + W - 10, y + 24, b -> ui.close());
    }

    private void logo(float x, float y, float w) {
        float g = 0.6f + 0.4f * (float) Math.sin(System.currentTimeMillis() / 500.0);
        ui.blob(x + 30, y + 26, 22, a(a1, (int) (60 * g)));
        ui.text("XX", x + 12, y + 12, TEXT, 20, true);
        float lw = ui.width("XX", 20, true);
        ui.text("XX", x + 12, y + 12, a(a1, (int) (90 * g)), 20, true);
        ui.text("CLIENT", x + 16 + lw, y + 15, a1, 7.5f, true);
        ui.text("v2 · free", x + 16 + lw, y + 25, MUTED, 6f, false);
        ui.hgrad(x + 10, y + 44, x + w - 10, y + 45, a(a1, 120), a(a2, 0));
    }

    /** Tiny vector icons so we never depend on font glyphs. */
    private void icon(String name, float cx, float cy, int c) {
        switch (name) {
            case "Mods":
                for (int i = 0; i < 4; i++) ui.round(cx - 5 + (i % 2) * 5.5f, cy - 5 + (i / 2) * 5.5f, cx - 0.5f + (i % 2) * 5.5f, cy - 0.5f + (i / 2) * 5.5f, 1.2f, c);
                break;
            case "Locker":
                ui.round(cx - 5, cy - 3, cx + 5, cy + 5, 1.5f, c);
                ui.round(cx - 3, cy - 6, cx + 3, cy - 2.6f, 1.5f, c);
                ui.round(cx - 2, cy - 5, cx + 2, cy - 3.4f, 0.8f, PANEL);
                ui.rect(cx - 5, cy - 0.3f, cx + 5, cy + 0.5f, PANEL);
                break;
            case "Themes":
                ui.round(cx - 5, cy - 5, cx + 5, cy + 5, 5, c);
                ui.round(cx - 3.5f, cy - 3.5f, cx + 3.5f, cy + 3.5f, 3.5f, PANEL);
                ui.round(cx - 2, cy - 2, cx + 2, cy + 2, 2, c);
                break;
            case "Music":
                ui.rect(cx + 1.5f, cy - 5.5f, cx + 3, cy + 3, c);
                ui.round(cx - 3.5f, cy + 0.5f, cx + 2.5f, cy + 5, 2.2f, c);
                ui.rect(cx + 1.5f, cy - 5.5f, cx + 5.5f, cy - 4, c);
                break;
            default:
                ui.round(cx - 5, cy - 5, cx + 5, cy + 5, 5, c);
                ui.round(cx - 2.2f, cy - 2.2f, cx + 2.2f, cy + 2.2f, 2.2f, PANEL);
                for (int i = 0; i < 6; i++) { double an = i * Math.PI / 3; float ox = (float) Math.cos(an) * 5.5f, oy = (float) Math.sin(an) * 5.5f; ui.round(cx + ox - 1.3f, cy + oy - 1.3f, cx + ox + 1.3f, cy + oy + 1.3f, 0.6f, c); }
                break;
        }
    }

    private void eq(float x, float y, float w, float h) {
        float[] bands = MusicPlayer.bands();
        int n = 4;
        for (int i = 0; i < n; i++) {
            float v = bands != null && bands.length > i * 2 ? Math.min(1, bands[i * 2] * 1.4f) : 0.3f;
            if (MusicPlayer.isPaused()) v = 0.15f;
            float bh = 2 + v * (h - 2);
            ui.round(x + i * (w / n), y - bh, x + i * (w / n) + w / n - 1.2f, y, 0.8f, i % 2 == 0 ? a1 : a2);
        }
    }

    private void header(float x, float y, float w, String title, String sub) {
        ui.text(title, x, y, TEXT, 14, true);
        ui.text(sub, x, y + 18, MUTED, 7, false);
    }

    private void searchBox(float x, float y, float w) {
        boolean act = !search.isEmpty();
        ui.round(x, y, x + w, y + 18, 9, CARD);
        if (act) ui.glow(x, y, x + w, y + 18, 9, 4, a(a1, 50));
        ui.round(x + 8, y + 5, x + 14, y + 11, 3, act ? a1 : MUTED);
        ui.round(x + 9.3f, y + 6.3f, x + 12.7f, y + 9.7f, 1.7f, CARD);
        ui.rect(x + 12.6f, y + 10.4f, x + 15.2f, y + 11.6f, act ? a1 : MUTED);
        String s = act ? search + (System.currentTimeMillis() / 450 % 2 == 0 ? "|" : "") : "Search... (just type)";
        ui.text(ui.clip(s, w - 30, 7, false), x + 20, y + 5.5f, act ? TEXT : DIM, 7, false);
    }

    // ------------------------------------------------------------------ switches / sliders
    private void toggle(float x, float y, boolean on, Object key) {
        float t = anim(key, on, 0.35f);
        int bg = mix(0xFF26262E, a1, t);
        if (t > 0.05f) ui.glow(x, y, x + 22, y + 11, 5.5f, 5, a(a1, (int) (70 * t)));
        ui.pill(x, y, x + 22, y + 11, bg);
        float kx = x + 1.5f + t * 11;
        ui.round(kx, y + 1.5f, kx + 8, y + 9.5f, 4, 0xFFFFFFFF);
    }

    private void sliderRow(float x, float y, float w, Setting.Num n) {
        float frac = (float) ((n.get() - n.min) / (n.max - n.min));
        float by = y + 4;
        ui.pill(x, by, x + w, by + 4, 0xFF22222A);
        ui.pill(x, by, x + Math.max(4, w * frac), by + 4, a1);
        ui.hgrad(x + 2, by, x + Math.max(4, w * frac), by + 4, a(a1, 0), a(a2, 255));
        float kx = x + w * frac;
        ui.blob(kx, by + 2, 8, a(a1, 110));
        ui.round(kx - 4, by - 2, kx + 4, by + 6, 4, 0xFFFFFFFF);
        hit(x - 4, y - 2, x + w + 4, y + 12, b -> { slider = n; sliderX = x; sliderW = w; drag(); });
    }

    private void drag() {
        if (slider == null) return;
        float f = Math.max(0, Math.min(1, (mx - sliderX) / sliderW));
        slider.set(slider.min + (slider.max - slider.min) * f);
        ui.save();
    }

    // ------------------------------------------------------------------ MODS
    private boolean listed(Module m) {
        if (m.category == Category.COSMETIC || m == Modules.THEME || m == Modules.PERFORMANCE || m == Modules.COSMETICS) return false;
        if (filter != null && m.category != filter) return false;
        String q = search.toLowerCase();
        return q.isEmpty() || m.name.toLowerCase().contains(q) || m.description.toLowerCase().contains(q);
    }

    private void mods(float x, float y, float w, float h) {
        header(x, y, w, "Mods", Modules.ALL.size() + " mods · click a card to toggle · ⋯ for options");
        searchBox(x + w - 190, y + 2, 162);
        // category chips
        float cy = y + 34, cx = x;
        List<Category> cats = new ArrayList<Category>();
        cats.add(null);
        for (Category c : Category.values()) if (c != Category.COSMETIC) {
            boolean any = false;
            for (Module m : Modules.ALL) if (m.category == c && m != Modules.THEME && m != Modules.PERFORMANCE) any = true;
            if (any) cats.add(c);
        }
        for (final Category c : cats) {
            String label = c == null ? "All" : c.title;
            float lw = ui.width(label, 7, true) + 14;
            boolean sel = filter == c, hv = in(cx, cy, cx + lw, cy + 15);
            float t = anim("chip" + label, sel, 0.3f);
            if (sel) ui.glow(cx, cy, cx + lw, cy + 15, 7.5f, 4, a(a1, 60));
            ui.pill(cx, cy, cx + lw, cy + 15, sel ? mix(CARD, a1, 0.25f + 0.1f * t) : hv ? CARD_HI : CARD);
            ui.text(label, cx + 7, cy + 4, sel ? TEXT : hv ? TEXT : MUTED, 7, true);
            hit(cx, cy, cx + lw, cy + 15, b -> { filter = c; scrollTarget = 0; ui.sound(); });
            cx += lw + 4;
            if (cx > x + w - 40) break;
        }
        // grid
        float gy = y + 56, gh = h - 56;
        List<Module> list = new ArrayList<Module>();
        for (Module m : Modules.ALL) if (listed(m)) list.add(m);
        int cols = Math.max(2, (int) (w / 150));
        float gap = 7, cw = (w - gap * (cols - 1)) / cols, chh = 64;
        int rows = (list.size() + cols - 1) / cols;
        maxScroll = Math.max(0, rows * (chh + gap) - gh);
        ui.scissor(x - 6, gy, x + w + 6, gy + gh);
        for (int i = 0; i < list.size(); i++) {
            final Module m = list.get(i);
            float px = x + (i % cols) * (cw + gap), py = gy + (i / cols) * (chh + gap) - scroll;
            if (py > gy + gh || py + chh < gy) continue;
            card(m, px, py, cw, chh, gy, gy + gh);
        }
        ui.noScissor();
        if (list.isEmpty()) ui.center("No mods match \"" + search + "\"", x + w / 2, gy + 40, MUTED, 8, false);
        scrollbar(x + w + 3, gy, gh);
    }

    private void card(final Module m, float x, float y, float w, float h, float clipTop, float clipBot) {
        boolean hv = in(x, Math.max(y, clipTop), x + w, Math.min(y + h, clipBot));
        float t = anim(m, hv, 0.25f), on = anim("on" + m.id, m.on(), 0.3f);
        if (on > 0.02f) ui.glow(x, y, x + w, y + h, 8, 6 + 4 * t, a(a1, (int) (55 * on)));
        ui.round(x, y, x + w, y + h, 8, mix(CARD, CARD_HI, t));
        if (on > 0.02f) {
            ui.round(x, y, x + w, y + h, 8, a(a1, (int) (16 * on)));
            ui.hgrad(x + 8, y, x + w - 8, y + 1.2f, a(a1, (int) (230 * on)), a(a2, (int) (230 * on)));
        }
        ui.text(ui.clip(m.name, w - 40, 8.5f, true), x + 9, y + 8, TEXT, 8.5f, true);
        ui.text(m.category.title.toUpperCase(), x + 9, y + 19, m.on() ? a1 : DIM, 5.5f, true);
        // two line description
        List<String> lines = wrap(m.description, w - 18, 6.2f, 2);
        for (int i = 0; i < lines.size(); i++) ui.text(lines.get(i), x + 9, y + 28 + i * 8.5f, MUTED, 6.2f, false);
        toggle(x + w - 31, y + 8, m.on(), "tg" + m.id);
        float oy = y + h - 15;
        if (m.key > 0) ui.text("[" + ui.keyName(m.key) + "]", x + 9, oy + 3.5f, DIM, 6, true);
        final boolean hasOpts = !m.settings.isEmpty() || true;
        if (hasOpts) {
            boolean ohv = in(x + w - 34, oy, x + w - 6, oy + 11);
            ui.round(x + w - 34, oy, x + w - 6, oy + 11, 5.5f, ohv ? a(a1, 90) : a(0xFFFFFF, 12));
            for (int i = 0; i < 3; i++) ui.round(x + w - 25 + i * 4, oy + 4.5f, x + w - 23 + i * 4, oy + 6.5f, 1, ohv ? TEXT : MUTED);
            hit(x + w - 34, oy, x + w - 6, oy + 11, b -> { page = m; scroll = scrollTarget = 0; tabChanged = System.currentTimeMillis(); ui.sound(); });
        }
        hit(Math.max(x, x), Math.max(y, clipTop), x + w, Math.min(y + h, clipBot), b -> {
            if (b == 1) { page = m; scroll = scrollTarget = 0; tabChanged = System.currentTimeMillis(); }
            else { m.toggle(); ui.save(); }
            ui.sound();
        });
    }

    private List<String> wrap(String s, float w, float size, int maxLines) {
        List<String> out = new ArrayList<String>();
        String[] words = s.split(" ");
        String cur = "";
        for (String wd : words) {
            String nx = cur.isEmpty() ? wd : cur + " " + wd;
            if (ui.width(nx, size, false) > w && !cur.isEmpty()) {
                out.add(cur);
                cur = wd;
                if (out.size() == maxLines) break;
            } else cur = nx;
        }
        if (out.size() < maxLines && !cur.isEmpty()) out.add(cur);
        else if (out.size() == maxLines && !cur.isEmpty()) out.set(maxLines - 1, ui.clip(out.get(maxLines - 1) + " " + cur, w, size, false));
        return out;
    }

    private void scrollbar(float x, float y, float h) {
        if (maxScroll <= 0) return;
        float th = Math.max(20, h * h / (h + maxScroll));
        float ty = y + (h - th) * (scroll / maxScroll);
        ui.pill(x, y, x + 2.5f, y + h, 0x10FFFFFF);
        ui.pill(x, ty, x + 2.5f, ty + th, a(a1, 160));
    }

    // ------------------------------------------------------------------ module page
    private void modulePage(float x, float y, float w, float h) {
        final Module m = page;
        boolean bh = in(x, y, x + 20, y + 20);
        ui.round(x, y, x + 20, y + 20, 6, bh ? a(a1, 80) : CARD);
        ui.round(x + 7, y + 9.2f, x + 13, y + 10.8f, 0.8f, TEXT);
        ui.round(x + 7, y + 9.2f, x + 9, y + 10.8f, 0.8f, TEXT);
        ui.text("‹", x + 6.5f, y + 4, TEXT, 11, true);
        hit(x, y, x + 20, y + 20, b -> { page = null; binding = false; tabChanged = System.currentTimeMillis(); ui.sound(); });
        ui.text(m.name, x + 28, y + 1, TEXT, 14, true);
        ui.text(m.category.title.toUpperCase(), x + 28, y + 19, a1, 6, true);
        toggle(x + w - 26, y + 4, m.on(), "tg" + m.id);
        hit(x + w - 30, y, x + w, y + 20, b -> { m.toggle(); ui.save(); ui.sound(); });
        float yy = y + 34;
        List<String> d = wrap(m.description, w, 7, 3);
        for (String l : d) { ui.text(l, x, yy, MUTED, 7, false); yy += 10; }
        yy += 6;
        // keybind row
        yy = row(x, yy, w, "Keybind", "Press to bind a key (Esc clears)");
        String kn = binding ? "press a key..." : m.key > 0 ? ui.keyName(m.key) : "none";
        float kw = ui.width(kn, 7, true) + 16;
        boolean khv = in(x + w - kw - 8, yy - 24, x + w - 8, yy - 10);
        ui.round(x + w - kw - 8, yy - 24, x + w - 8, yy - 10, 7, binding ? a(a1, 120) : khv ? CARD_HI : 0xFF1C1C24);
        ui.text(kn, x + w - kw, yy - 20.5f, binding ? TEXT : MUTED, 7, true);
        hit(x + w - kw - 8, yy - 24, x + w - 8, yy - 10, b -> { binding = !binding; ui.sound(); });
        for (final Setting<?> s : m.settings) {
            if (yy > y + h - 10) break;
            if (s instanceof Setting.Bool) {
                yy = row(x, yy, w, s.label, null);
                final Setting.Bool bs = (Setting.Bool) s;
                toggle(x + w - 34, yy - 23, bs.get(), s);
                hit(x, yy - 28, x + w, yy - 6, b -> { bs.set(!bs.get()); ui.save(); ui.sound(); });
            } else if (s instanceof Setting.Num) {
                final Setting.Num n = (Setting.Num) s;
                yy = row(x, yy, w, s.label, null);
                String v = n.display();
                ui.text(v, x + w - 10 - ui.width(v, 7, true), yy - 21, a1, 7, true);
                sliderRow(x + w - 200, yy - 20, 150, n);
            } else if (s instanceof Setting.Mode) {
                final Setting.Mode md = (Setting.Mode) s;
                if (md.options.length <= 6 && md.options.length * 52 < w * 0.62f) {
                    yy = row(x, yy, w, s.label, null);
                    float bx = x + w - 10;
                    for (int i = md.options.length - 1; i >= 0; i--) {
                        final String o = md.options[i];
                        String lbl = pretty(o);
                        float bw = ui.width(lbl, 6.5f, true) + 12;
                        bx -= bw + 3;
                        boolean sel = md.is(o), hv = in(bx, yy - 24, bx + bw, yy - 10);
                        if (sel) ui.glow(bx, yy - 24, bx + bw, yy - 10, 7, 3, a(a1, 70));
                        ui.pill(bx, yy - 24, bx + bw, yy - 10, sel ? a(a1, 230) : hv ? CARD_HI : 0xFF1C1C24);
                        ui.text(lbl, bx + 6, yy - 20.5f, sel ? 0xFF0A0A0E : MUTED, 6.5f, true);
                        hit(bx, yy - 24, bx + bw, yy - 10, b -> { md.set(o); ui.save(); ui.sound(); });
                    }
                } else {
                    yy = row(x, yy, w, s.label, null);
                    String v = pretty(md.get());
                    float vw2 = Math.max(70, ui.width(v, 7, true) + 30);
                    float bx = x + w - 10 - vw2;
                    ui.round(bx, yy - 24, bx + vw2, yy - 10, 7, 0xFF1C1C24);
                    ui.center(v, bx + vw2 / 2, yy - 20.5f, TEXT, 7, true);
                    boolean lh = in(bx, yy - 24, bx + 14, yy - 10), rh = in(bx + vw2 - 14, yy - 24, bx + vw2, yy - 10);
                    ui.text("‹", bx + 5, yy - 22, lh ? a1 : MUTED, 8, true);
                    ui.text("›", bx + vw2 - 9, yy - 22, rh ? a1 : MUTED, 8, true);
                    hit(bx, yy - 24, bx + vw2 / 2, yy - 10, b -> { md.cycle(-1); ui.save(); ui.sound(); });
                    hit(bx + vw2 / 2, yy - 24, bx + vw2, yy - 10, b -> { md.cycle(1); ui.save(); ui.sound(); });
                }
            } else if (s instanceof Setting.Color) {
                final Setting.Color cs = (Setting.Color) s;
                yy = row(x, yy, w, s.label, null);
                float bx = x + w - 10;
                for (int i = Setting.Color.PALETTE.length - 1; i >= 0; i--) {
                    final int col = Setting.Color.PALETTE[i];
                    bx -= 14;
                    boolean sel = (cs.get() & 0xFFFFFF) == (col & 0xFFFFFF);
                    if (sel) ui.glow(bx, yy - 23, bx + 11, yy - 12, 5.5f, 4, a(col, 160));
                    ui.round(bx, yy - 23, bx + 11, yy - 12, 5.5f, col);
                    if (sel) ui.round(bx + 3.5f, yy - 19.5f, bx + 7.5f, yy - 15.5f, 2, 0xFF0A0A0E);
                    hit(bx, yy - 23, bx + 11, yy - 12, b -> { cs.set(col); ui.save(); ui.sound(); });
                }
            }
        }
    }

    private static String pretty(String v) {
        if (v.startsWith("knife_")) v = v.substring(6);
        if (v.isEmpty()) return v;
        return Character.toUpperCase(v.charAt(0)) + v.substring(1);
    }

    /** One settings row card; returns the y after it. */
    private float row(float x, float y, float w, String label, String sub) {
        ui.round(x, y, x + w, y + 26, 7, CARD);
        ui.text(label, x + 10, y + (sub == null ? 9 : 5), TEXT, 7.5f, true);
        if (sub != null) ui.text(sub, x + 10, y + 15, DIM, 6, false);
        return y + 30;
    }

    // ------------------------------------------------------------------ LOCKER
    private void locker(float x, float y, float w, float h) {
        header(x, y, w, "Locker", Catalog.ALL.size() + " cosmetics · all free · only you see them on your player");
        // enable toggle
        ui.text("Show cosmetics", x + w - 134, y + 5, MUTED, 7, true);
        toggle(x + w - 50, y + 3, Modules.COSMETICS.on(), "cos-on");
        hit(x + w - 139, y, x + w - 24, y + 16, b -> { Modules.COSMETICS.toggle(); ui.save(); ui.sound(); });

        float pw = Math.min(190, w * 0.34f), py = y + 34, ph = h - 34;
        // preview stage
        ui.round(x, py, x + pw, py + ph, 10, PANEL);
        ui.blob(x + pw / 2, py + ph * 0.62f, pw * 0.55f, a(a1, 40));
        ui.blob(x + pw / 2, py + ph - 26, pw * 0.4f, a(a2, 40));
        ui.round(x + pw / 2 - pw * 0.32f, py + ph - 30, x + pw / 2 + pw * 0.32f, py + ph - 24, 3, a(a1, 50));
        if (!draggingPlayer) playerYaw += 0.35f;
        ui.scissor(x, py, x + pw, py + ph);
        ui.player(x + pw / 2, py + ph - 28, ph * 0.46f, playerYaw, -8);
        ui.noScissor();
        ui.center("drag to rotate", x + pw / 2, py + 8, DIM, 6, false);
        hit(x, py, x + pw, py + ph, b -> { draggingPlayer = true; lastMx = mx; });

        // slot tabs
        float gx = x + pw + 10, gw = w - pw - 10;
        float sx = gx, sy = py;
        Catalog.Slot[] slots = Catalog.Slot.values();
        for (int i = 0; i < slots.length; i++) {
            final int idx = i;
            String lbl = slots[i].label;
            float lw = ui.width(lbl, 6.8f, true) + 14;
            if (sx + lw > gx + gw) { sx = gx; sy += 18; }
            boolean sel = lockerSlot == i, hv = in(sx, sy, sx + lw, sy + 15);
            boolean equipped = !"none".equals(equippedId(slots[i]));
            ui.pill(sx, sy, sx + lw, sy + 15, sel ? a(a1, 220) : hv ? CARD_HI : CARD);
            ui.text(lbl, sx + 7, sy + 4.2f, sel ? 0xFF0A0A0E : TEXT, 6.8f, true);
            if (equipped && !sel) ui.round(sx + lw - 5, sy + 2, sx + lw - 2, sy + 5, 1.5f, a1);
            hit(sx, sy, sx + lw, sy + 15, b -> { lockerSlot = idx; scrollTarget = scroll = 0; ui.sound(); });
            sx += lw + 4;
        }
        final Catalog.Slot slot = slots[lockerSlot];
        float gy = sy + 22, gh = py + ph - gy;
        List<Catalog.Item> items = new ArrayList<Catalog.Item>();
        items.add(null); // "none"
        items.addAll(Catalog.of(slot));
        int cols = Math.max(3, (int) (gw / 84));
        float gap = 6, tw = (gw - gap * (cols - 1)) / cols, th = tw + 22;
        int rows = (items.size() + cols - 1) / cols;
        maxScroll = Math.max(0, rows * (th + gap) - gh);
        String eq = equippedId(slot);
        ui.scissor(gx - 6, gy, gx + gw + 6, gy + gh);
        for (int i = 0; i < items.size(); i++) {
            final Catalog.Item it = items.get(i);
            float tx = gx + (i % cols) * (tw + gap), ty = gy + (i / cols) * (th + gap) - scroll;
            if (ty > gy + gh || ty + th < gy) continue;
            final String id = it == null ? "none" : it.id;
            boolean sel = id.equals(eq);
            boolean hv = in(tx, Math.max(ty, gy), tx + tw, Math.min(ty + th, gy + gh));
            float t = anim("it" + slot + id, hv || sel, 0.3f);
            int rc = it == null ? MUTED : it.rarityColor();
            if (sel) ui.glow(tx, ty, tx + tw, ty + th, 8, 7, a(a1, 90));
            else if (t > 0.02f) ui.glow(tx, ty, tx + tw, ty + th, 8, 5, a(rc, (int) (40 * t)));
            ui.round(tx, ty, tx + tw, ty + th, 8, mix(CARD, CARD_HI, t));
            ui.round(tx + 3, ty + 3, tx + tw - 3, ty + tw - 3, 6, 0xFF07070A);
            ui.blob(tx + tw / 2, ty + tw / 2, tw * 0.42f, a(rc, 26));
            if (it == null) {
                ui.round(tx + tw / 2 - 12, ty + tw / 2 - 12, tx + tw / 2 + 12, ty + tw / 2 + 12, 12, a(MUTED, 120));
                ui.round(tx + tw / 2 - 10, ty + tw / 2 - 10, tx + tw / 2 + 10, ty + tw / 2 + 10, 10, 0xFF07070A);
                ui.rect(tx + tw / 2 - 10, ty + tw / 2 - 1, tx + tw / 2 + 10, ty + tw / 2 + 1, a(MUTED, 120));
            } else {
                int tex = Thumbs.get(ui, it, a1, a2);
                if (tex >= 0) {
                    float s = (tw - 8) * (1 + 0.04f * t);
                    ui.image(tex, tx + tw / 2 - s / 2, ty + tw / 2 - s / 2, s, s, 0xFFFFFFFF);
                } else {
                    float sp = (System.currentTimeMillis() % 1000) / 1000f;
                    ui.round(tx + tw / 2 - 2, ty + tw / 2 - 2, tx + tw / 2 + 2, ty + tw / 2 + 2, 2, a(a1, (int) (120 + 120 * Math.sin(sp * Math.PI * 2))));
                }
            }
            ui.text(ui.clip(it == null ? "None" : it.name, tw - 10, 6.8f, true), tx + 6, ty + tw + 1, TEXT, 6.8f, true);
            ui.text(it == null ? "unequip" : it.rarity.toUpperCase() + " · " + it.theme, tx + 6, ty + tw + 10.5f, it == null ? DIM : rc, 5.2f, true);
            ui.rect(tx + 8, ty + th - 1.5f, tx + tw - 8, ty + th - 0.5f, a(rc, sel ? 255 : 90));
            if (sel) {
                ui.pill(tx + tw - 30, ty + 6, tx + tw - 6, ty + 15, a(a1, 230));
                ui.center("ON", tx + tw - 18, ty + 8, 0xFF0A0A0E, 5.5f, true);
            }
            hit(tx, Math.max(ty, gy), tx + tw, Math.min(ty + th, gy + gh), b -> { equip(slot, id); ui.sound(); });
        }
        ui.noScissor();
        scrollbar(gx + gw + 3, gy, gh);
    }

    private static Setting.Mode slotSetting(Catalog.Slot s) {
        switch (s) {
            case CAPE: return Modules.COS_CAPE;
            case HAT: return Modules.COS_HAT;
            case FACE: return Modules.COS_FACE;
            case HALO: return Modules.COS_HALO;
            case WINGS: return Modules.COS_WINGS;
            case BACK: return Modules.COS_BACK;
            case AURA: return Modules.COS_AURA;
            default: return Modules.COS_PET;
        }
    }
    private static String equippedId(Catalog.Slot s) { return slotSetting(s).get(); }
    private void equip(Catalog.Slot s, String id) {
        slotSetting(s).set(id);
        if (!Modules.COSMETICS.on()) Modules.COSMETICS.toggle();
        ui.save();
    }

    // ------------------------------------------------------------------ THEMES
    private void themes(float x, float y, float w, float h) {
        header(x, y, w, "Themes", "Full black UI, glowing accents. Applies to the HUD, menus, effects and the launcher.");
        float gy = y + 36;
        int cols = Math.max(3, (int) (w / 110));
        float gap = 6, tw = (w - gap * (cols - 1)) / cols, th = 40;
        String cur = Modules.THEME_MODE.get();
        for (int i = 0; i < Palette.IDS.length; i++) {
            final String id = Palette.IDS[i];
            float tx = x + (i % cols) * (tw + gap), ty = gy + (i / cols) * (th + gap);
            int[] p = Palette.pair(id);
            boolean sel = id.equals(cur), hv = in(tx, ty, tx + tw, ty + th);
            float t = anim("th" + id, hv || sel, 0.3f);
            ui.glow(tx, ty, tx + tw, ty + th, 8, 4 + 6 * t, a(p[0], (int) ((sel ? 110 : 30) + 40 * t)));
            ui.round(tx, ty, tx + tw, ty + th, 8, 0xFF07070A);
            ui.blob(tx + tw * 0.3f, ty + th * 0.55f, th * 0.7f, a(p[0], 70));
            ui.blob(tx + tw * 0.75f, ty + th * 0.45f, th * 0.6f, a(p[1], 60));
            ui.hgrad(tx + 10, ty + th - 11, tx + tw - 10, ty + th - 8.5f, p[0], p[1]);
            ui.text(Palette.NAMES[i], tx + 10, ty + 9, TEXT, 8, true);
            if (sel) { ui.pill(tx + tw - 36, ty + 8, tx + tw - 8, ty + 18, p[0]); ui.center("ACTIVE", tx + tw - 22, ty + 10.3f, 0xFF0A0A0E, 5.2f, true); }
            hit(tx, ty, tx + tw, ty + th, b -> { Modules.THEME_MODE.set(id); ui.save(); ui.sound(); });
        }
        float yy = gy + ((Palette.IDS.length + cols - 1) / cols) * (th + gap) + 4;
        yy = row(x, yy, w, "Glow intensity", null);
        ui.text(Modules.GLOW.display(), x + w - 10 - ui.width(Modules.GLOW.display(), 7, true), yy - 21, a1, 7, true);
        sliderRow(x + w - 200, yy - 20, 150, Modules.GLOW);
        yy = row(x, yy, w, "Beat-reactive glow", null);
        toggle(x + w - 34, yy - 23, Modules.BEAT_SYNC.on(), "beat");
        hit(x, yy - 30, x + w, yy - 4, b -> { Modules.BEAT_SYNC.toggle(); ui.save(); ui.sound(); });
    }

    // ------------------------------------------------------------------ MUSIC
    private void music(float x, float y, float w, float h) {
        header(x, y, w, "Music", MusicPlayer.count() + " tracks · add songs from the launcher (search + download) · lyrics are automatic");
        float cy = y + 36, chh = 92;
        ui.round(x, cy, x + w, cy + chh, 10, PANEL);
        ui.blob(x + 50, cy + chh / 2, 60, a(a1, 50));
        // vinyl
        float vx = x + 48, vy = cy + chh / 2, vr = 34;
        double spin = MusicPlayer.isPaused() ? 0 : System.currentTimeMillis() / 600.0;
        ui.round(vx - vr, vy - vr, vx + vr, vy + vr, vr, 0xFF050506);
        for (int i = 0; i < 4; i++) { float r = vr - 5 - i * 6; ui.round(vx - r, vy - r, vx + r, vy + r, r, i % 2 == 0 ? 0xFF0B0B0E : 0xFF08080A); }
        ui.round(vx - 11, vy - 11, vx + 11, vy + 11, 11, a1);
        ui.round(vx - 3, vy - 3, vx + 3, vy + 3, 3, 0xFF050506);
        float hx = vx + (float) Math.cos(spin) * 20, hy = vy + (float) Math.sin(spin) * 20;
        ui.round(hx - 1.5f, hy - 1.5f, hx + 1.5f, hy + 1.5f, 1.5f, a(0xFFFFFF, 90));
        String title = MusicPlayer.current() == null ? "Nothing playing" : MusicPlayer.current();
        ui.text(ui.clip(title, w - 120, 12, true), x + 96, cy + 14, TEXT, 12, true);
        ui.text(ui.clip(MusicPlayer.artist(), w - 120, 7.5f, false), x + 96, cy + 31, MUTED, 7.5f, false);
        double pos = MusicPlayer.position(), dur = Math.max(1, MusicPlayer.duration());
        float bx = x + 96, bw = w - 110, by = cy + 50;
        ui.pill(bx, by, bx + bw, by + 3, 0xFF22222A);
        ui.pill(bx, by, bx + (float) (bw * Math.min(1, pos / dur)), by + 3, a1);
        ui.text(time(pos), bx, by + 6, DIM, 6, false);
        ui.text(time(dur), bx + bw - ui.width(time(dur), 6, false), by + 6, DIM, 6, false);
        // controls
        float ccx = bx + bw / 2, ccy = cy + 76;
        ctrl(ccx - 26, ccy, 0, b -> MusicPlayer.prev());
        ctrl(ccx, ccy, MusicPlayer.isPaused() || MusicPlayer.current() == null ? 1 : 2, b -> { if (MusicPlayer.current() == null) MusicPlayer.next(); else MusicPlayer.togglePause(); });
        ctrl(ccx + 26, ccy, 3, b -> MusicPlayer.next());
        eq(bx, ccy + 6, 30, 14);
        // settings rows
        float yy = cy + chh + 8;
        yy = row(x, yy, w, "Volume", null);
        ui.text(Modules.MUSIC_VOLUME.display(), x + w - 10 - ui.width(Modules.MUSIC_VOLUME.display(), 7, true), yy - 21, a1, 7, true);
        sliderRow(x + w - 200, yy - 20, 150, Modules.MUSIC_VOLUME);
        yy = row(x, yy, w, "Lyrics in game (pill + giant 3D text)", null);
        toggle(x + w - 34, yy - 23, Modules.LYRICS.on(), "lyr");
        hit(x, yy - 30, x + w, yy - 4, b -> { Modules.LYRICS.toggle(); ui.save(); ui.sound(); });
        yy = row(x, yy, w, "3D world lyrics", null);
        toggle(x + w - 34, yy - 23, Modules.LYRICS_3D.get(), "lyr3");
        hit(x, yy - 30, x + w, yy - 4, b -> { Modules.LYRICS_3D.set(!Modules.LYRICS_3D.get()); ui.save(); ui.sound(); });
        yy = row(x, yy, w, "Shuffle", null);
        toggle(x + w - 34, yy - 23, Modules.MUSIC_SHUFFLE.get(), "shuf");
        hit(x, yy - 30, x + w, yy - 4, b -> { Modules.MUSIC_SHUFFLE.set(!Modules.MUSIC_SHUFFLE.get()); ui.save(); ui.sound(); });
        ui.text("Keys:  [  previous   ·   ]  next   ·   \\  pause", x, Math.min(yy + 2, y + h - 8), DIM, 6.5f, false);
    }

    private void ctrl(float cx, float cy, int kind, Act a) {
        boolean hv = in(cx - 10, cy - 10, cx + 10, cy + 10);
        boolean main = kind == 1 || kind == 2;
        float r = main ? 11 : 9;
        if (main) ui.glow(cx - r, cy - r, cx + r, cy + r, r, 5, a(a1, 80));
        ui.round(cx - r, cy - r, cx + r, cy + r, r, main ? a1 : hv ? CARD_HI : CARD);
        int c = main ? 0xFF0A0A0E : TEXT;
        if (kind == 2) { ui.rect(cx - 3.5f, cy - 4, cx - 1.2f, cy + 4, c); ui.rect(cx + 1.2f, cy - 4, cx + 3.5f, cy + 4, c); }
        else if (kind == 1) { for (int i = 0; i < 8; i++) ui.rect(cx - 2.5f + i * 0.8f, cy - 4 + i * 0.5f, cx - 1.7f + i * 0.8f, cy + 4 - i * 0.5f, c); }
        else {
            int dir = kind == 0 ? -1 : 1;
            for (int i = 0; i < 6; i++) { float px = cx + dir * (-2.5f + i * 0.8f); ui.rect(Math.min(px, px + dir * 0.8f), cy - 3.5f + i * 0.6f, Math.max(px, px + dir * 0.8f), cy + 3.5f - i * 0.6f, c); }
            ui.rect(cx + dir * 3 - 0.6f, cy - 3.5f, cx + dir * 3 + 0.6f, cy + 3.5f, c);
        }
        hit(cx - r, cy - r, cx + r, cy + r, b -> { a.run(b); ui.sound(); });
    }

    private static String time(double s) { int t = (int) s; return (t / 60) + ":" + (t % 60 < 10 ? "0" : "") + (t % 60); }

    // ------------------------------------------------------------------ SETTINGS
    private void settings(float x, float y, float w, float h) {
        header(x, y, w, "Settings", "Performance, HUD and client info");
        float yy = y + 36;
        yy = row(x, yy, w, "Effects quality", "Low keeps 100+ FPS on weak laptops; Ultra for strong PCs");
        String[] q = Modules.QUALITY.options;
        float bx = x + w - 10;
        for (int i = q.length - 1; i >= 0; i--) {
            final String o = q[i];
            float bw = ui.width(pretty(o), 6.5f, true) + 14;
            bx -= bw + 3;
            boolean sel = Modules.QUALITY.is(o), hv = in(bx, yy - 24, bx + bw, yy - 10);
            if (sel) ui.glow(bx, yy - 24, bx + bw, yy - 10, 7, 3, a(a1, 70));
            ui.pill(bx, yy - 24, bx + bw, yy - 10, sel ? a(a1, 230) : hv ? CARD_HI : 0xFF1C1C24);
            ui.text(pretty(o), bx + 7, yy - 20.5f, sel ? 0xFF0A0A0E : MUTED, 6.5f, true);
            hit(bx, yy - 24, bx + bw, yy - 10, b -> { Modules.QUALITY.set(o); ui.save(); ui.sound(); });
        }
        yy = boolRow(x, yy, w, "30 FPS in menus", Modules.FPS_LIMIT_MENU);
        yy = boolRow(x, yy, w, "Pause effects when tabbed out", Modules.PAUSE_FX_UNFOCUSED);
        yy = row(x, yy, w, "HUD layout", null);
        String[] lay = Modules.HUD_LAYOUT.options;
        bx = x + w - 10;
        for (int i = lay.length - 1; i >= 0; i--) {
            final String o = lay[i];
            float bw = ui.width(pretty(o), 6.5f, true) + 14;
            bx -= bw + 3;
            boolean sel = Modules.HUD_LAYOUT.is(o);
            ui.pill(bx, yy - 24, bx + bw, yy - 10, sel ? a(a1, 230) : 0xFF1C1C24);
            ui.text(pretty(o), bx + 7, yy - 20.5f, sel ? 0xFF0A0A0E : MUTED, 6.5f, true);
            hit(bx, yy - 24, bx + bw, yy - 10, b -> { Modules.HUD_LAYOUT.set(o); ui.save(); ui.sound(); });
        }
        // credits card
        float cy = Math.max(yy + 6, y + h - 70);
        ui.glow(x, cy, x + w, cy + 64, 10, 6, a(a2, 40));
        ui.round(x, cy, x + w, cy + 64, 10, PANEL);
        ui.blob(x + w - 60, cy + 32, 60, a(a1, 45));
        ui.text("XX CLIENT", x + 14, cy + 12, TEXT, 13, true);
        ui.text("Legit PvP client · visuals, HUD, cosmetics, music. No cheats, no ESP, no reach.", x + 14, cy + 30, MUTED, 6.5f, false);
        ui.text("Made by " + CREDIT + " on Discord", x + 14, cy + 44, a1, 7, true);
        ui.text("Right Shift opens this menu", x + w - 14 - ui.width("Right Shift opens this menu", 6.5f, false), cy + 12, DIM, 6.5f, false);
    }

    private float boolRow(float x, float y, float w, String label, final Setting.Bool s) {
        float yy = row(x, y, w, label, null);
        toggle(x + w - 34, yy - 23, s.get(), s);
        hit(x, yy - 30, x + w, yy - 4, b -> { s.set(!s.get()); ui.save(); ui.sound(); });
        return yy;
    }

    // ------------------------------------------------------------------ input
    public void click(int mouseX, int mouseY, int button) {
        mx = mouseX; my = mouseY;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (mx >= h.x1 && mx < h.x2 && my >= h.y1 && my < h.y2) { h.act.run(button); return; }
        }
    }

    public void drag(int mouseX, int mouseY) {
        mx = mouseX; my = mouseY;
        if (slider != null) drag();
        if (draggingPlayer) { playerYaw += (mx - lastMx) * 1.6f; lastMx = mx; }
    }

    public void release() { slider = null; draggingPlayer = false; }

    public void scroll(float amount) { scrollTarget = Math.max(0, Math.min(maxScroll, scrollTarget - amount * 28)); }

    /** keyCode is the platform key; esc/back flags are resolved by the screen. Returns true to close. */
    public boolean key(char chr, int keyCode, boolean esc, boolean backspace, boolean closeKey) {
        if (binding && page != null) {
            if (keyCode == -2) return false; // typed character event, the key event does the binding
            page.key = esc ? -1 : keyCode;
            binding = false;
            ui.save();
            return false;
        }
        if (esc || closeKey) {
            if (page != null && !closeKey) { page = null; return false; }
            return true;
        }
        if (backspace) { if (!search.isEmpty()) search = search.substring(0, search.length() - 1); return false; }
        if ((Character.isLetterOrDigit(chr) || chr == ' ') && search.length() < 24) {
            search += chr;
            if (tab != 0) { tab = 0; page = null; tabChanged = System.currentTimeMillis(); }
            scrollTarget = 0;
        }
        return false;
    }
}
