package gg.xx.crystal.hud;

import gg.xx.crystal.config.Config;
import gg.xx.crystal.module.Category;
import gg.xx.crystal.module.Module;
import gg.xx.crystal.module.Modules;
import gg.xx.crystal.module.Setting;
import gg.xx.crystal.render.R;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/**
 * Lunar-style HUD editor: drag to move (snaps to edges, centre and other elements), drag the corner handle or scroll
 * to resize, right-click an element for its settings. The side panel turns HUD modules on and off.
 */
public class HudEditor extends Screen {
    private final Screen parent;
    private HudElement drag, hover;
    private double offX, offY;
    private float snapX = -1, snapY = -1;
    private float doneX, doneY, resetX, resetY;
    private static final float BW = 56, BH = 18;
    // side panel
    private static final float PW = 140, PY = 36, ROW = 15;
    private float PX;
    private boolean listOpen;
    private float modsX;
    private float listScroll;
    // resize handle
    private HudElement sizing;
    private float sizeW0, sizeH0;
    // settings popover
    private HudElement pop;
    private float popX, popY, popW = 150, popH;
    private Setting.Num popDrag;
    private final java.util.List<Object[]> hits = new java.util.ArrayList<>();

    public HudEditor(Screen parent) { super(Text.literal("HUD Editor")); this.parent = parent; }

    @Override public boolean shouldPause() { return false; }
    @Override public void renderBackground(DrawContext ctx, int mx, int my, float d) { }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        R.bind(ctx);
        float sw = width, sh = height;
        R.rect(0, 0, sw, sh, 0x44000000);
        // grid
        for (float x = 0; x < sw; x += 20) R.rect(x, 0, x + 0.5f, sh, 0x0CFFFFFF);
        for (float y = 0; y < sh; y += 20) R.rect(0, y, sw, y + 0.5f, 0x0CFFFFFF);
        R.rect(sw / 2 - 0.5f, 0, sw / 2 + 0.5f, sh, snapX == sw / 2 ? R.a(Modules.accent(), 200) : 0x22FFFFFF);
        R.rect(0, sh / 2 - 0.5f, sw, sh / 2 + 0.5f, snapY == sh / 2 ? R.a(Modules.accent(), 200) : 0x22FFFFFF);
        if (drag != null) {
            if (snapX >= 0 && snapX != sw / 2) R.rect(snapX - 0.5f, 0, snapX + 0.5f, sh, R.a(Modules.accent(), 160));
            if (snapY >= 0 && snapY != sh / 2) R.rect(0, snapY - 0.5f, sw, snapY + 0.5f, R.a(Modules.accent(), 160));
        }

        Hud.drawAll(ctx, true);

        hover = drag != null ? drag : sizing != null ? sizing : at(mx, my);
        for (HudElement e : Hud.ALL) {
            if (!e.module.on()) continue;
            float x = e.x(sw), y = e.y(sh), w = e.w * e.scale, h = e.h * e.scale;
            boolean hv = e == hover;
            R.ring(x - 2, y - 2, x + w + 2, y + h + 2, 4, hv ? 1.5f : 1, hv ? R.a(Modules.accent(), 255) : 0x40FFFFFF);
            if (hv) {
                String s = e.module.name + "  " + Math.round(e.scale * 100) + "%";
                float tw = R.width(s, 7, true) + 10, ty = y - 15 < 2 ? y + h + 4 : y - 15;
                R.round(x - 2, ty, x - 2 + tw, ty + 11, 3, R.a(Modules.accent(), 230));
                R.text(s, x + 3, ty + 2.5f, 0xFF0A0A0F, 7, true);
                // corner resize handle
                R.round(x + w - 1, y + h - 1, x + w + 5, y + h + 5, 2, R.a(Modules.accent(), 255));
                R.ring(x + w - 1, y + h - 1, x + w + 5, y + h + 5, 2, 1, 0xCC0A0A0F);
            }
        }

        // help + buttons
        hits.clear();
        PX = (width - PW) / 2f;
        if (drag == null && sizing == null) { bar(sw, mx, my); if (listOpen) list(mx, my); }
        if (pop != null) popover(mx, my);
    }

    // ------------------------------------------------------------------ side panel: HUD modules
    private java.util.List<Module> hudModules() {
        java.util.List<Module> l = new java.util.ArrayList<>();
        for (Module m : Modules.ALL) if (m.category == Category.HUD) l.add(m);
        return l;
    }

    private void list(int mx, int my) {
        var mods = hudModules();
        float maxH = height - PY - 8, h = Math.min(maxH, 26 + mods.size() * ROW + 4);
        R.glass(PX, PY, PX + PW, PY + h, 8, 0.9f);
        R.text("HUD MODULES", PX + 9, PY + 8, R.a(Modules.accent(), 255), 7, true);
        float max = Math.max(0, 26 + mods.size() * ROW + 4 - h);
        listScroll = Math.max(0, Math.min(max, listScroll));
        R.scissor(PX, PY + 22, PX + PW, PY + h - 3);
        float y = PY + 24 - listScroll;
        for (Module m : mods) {
            boolean hv = mx >= PX && mx < PX + PW && my >= y && my < y + ROW && my > PY + 22 && my < PY + h - 3;
            if (hv) R.round(PX + 4, y, PX + PW - 4, y + ROW - 1, 4, 0x14FFFFFF);
            R.text(R.clip(m.name, PW - 44, 7, false), PX + 9, y + 4, m.on() ? 0xFFF4F4FA : 0xFF8A8AA0, 7, false);
            toggle(PX + PW - 28, y + 3.5f, m.on());
            if (my > PY + 22 && my < PY + h - 3) hits.add(new Object[]{ new float[]{ PX, y, PX + PW, y + ROW }, (Runnable) () -> { m.toggle(); Config.markDirty(); } });
            y += ROW;
        }
        R.noScissor();
        hits.add(new Object[]{ new float[]{ PX, PY, PX + PW, PY + h }, null });
    }

    private void toggle(float x, float y, boolean on) {
        R.pill(x, y, x + 18, y + 8, on ? R.a(Modules.accent(), 230) : 0x30FFFFFF);
        R.circle(on ? x + 14 : x + 4, y + 4, 3, 0xFFFFFFFF);
    }

    // ------------------------------------------------------------------ settings popover
    private void popover(int mx, int my) {
        Module m = pop.module;
        float x = popX, y = popY, w = popW;
        float h = 24 + m.settings.size() * 16 + 40;
        popH = h;
        if (x + w > width - 4) x = popX = width - 4 - w;
        if (y + h > height - 4) y = popY = Math.max(4, height - 4 - h);
        R.glow(x, y, x + w, y + h, 8, 10, 0x50000000);
        R.glass(x, y, x + w, y + h, 8, 0.95f);
        R.text(m.name, x + 9, y + 8, 0xFFF4F4FA, 8, true);
        float ry = y + 24;
        for (Setting<?> st : m.settings) {
            float rx = x + 9, rw = w - 18;
            R.text(R.clip(st.label, rw - 52, 7, false), rx, ry + 3, 0xFFC8C8D8, 7, false);
            if (st instanceof Setting.Bool b) {
                toggle(rx + rw - 18, ry + 2, b.get());
                hits.add(new Object[]{ new float[]{ x, ry, x + w, ry + 14 }, (Runnable) () -> { b.set(!b.get()); Config.markDirty(); } });
            } else if (st instanceof Setting.Mode md) {
                String v = md.get();
                float vw = R.width(v, 7, true) + 10;
                R.round(rx + rw - vw, ry + 0.5f, rx + rw, ry + 12, 4, 0x22FFFFFF);
                R.center(v, rx + rw - vw / 2, ry + 3, R.a(Modules.accent(), 255), 7, true);
                hits.add(new Object[]{ new float[]{ x, ry, x + w, ry + 14 }, (Runnable) () -> { md.cycle(1); Config.markDirty(); } });
            } else if (st instanceof Setting.Num n) {
                float sx = rx + rw - 58, sw2 = 58;
                float t = (float) ((n.get() - n.min) / (n.max - n.min));
                R.pill(sx, ry + 5, sx + sw2, ry + 8, 0x26FFFFFF);
                R.pill(sx, ry + 5, sx + Math.max(3, sw2 * t), ry + 8, R.a(Modules.accent(), 255));
                R.circle(sx + sw2 * t, ry + 6.5f, 3.5f, 0xFFFFFFFF);
                R.right(n.display(), sx - 4, ry + 3, 0xFF8A8AA0, 6, false);
                hits.add(new Object[]{ new float[]{ sx - 4, ry, sx + sw2 + 4, ry + 14 }, n });
            } else if (st instanceof Setting.Color c) {
                R.circle(rx + rw - 6, ry + 6, 5, c.get());
                R.ring(rx + rw - 11, ry + 1, rx + rw - 1, ry + 11, 5, 1, 0x60FFFFFF);
                hits.add(new Object[]{ new float[]{ x, ry, x + w, ry + 14 }, (Runnable) () -> { c.cycle(); Config.markDirty(); } });
            } else if (st instanceof Setting.Action a) {
                hits.add(new Object[]{ new float[]{ x, ry, x + w, ry + 14 }, a.get() });
            }
            ry += 16;
        }
        float bw = (w - 22) / 2, by = y + h - 22;
        HudElement e = pop;
        small("Reset", x + 9, by, bw, mx, my, () -> { e.reset(); Config.markDirty(); });
        small("Hide", x + 13 + bw, by, bw, mx, my, () -> { e.module.setEnabled(false); pop = null; Config.markDirty(); });
        hits.add(new Object[]{ new float[]{ x, y, x + w, y + h }, null });
    }

    private void small(String s, float x, float y, float w, int mx, int my, Runnable r) {
        boolean hv = mx >= x && mx < x + w && my >= y && my < y + 14;
        R.round(x, y, x + w, y + 14, 5, hv ? 0x30FFFFFF : 0x1CFFFFFF);
        R.center(s, x + w / 2, y + 3.5f, 0xFFF4F4FA, 7, true);
        hits.add(new Object[]{ new float[]{ x, y, x + w, y + 14 }, r });
    }

    private static boolean inR(Object[] h, double mx, double my) { float[] r = (float[]) h[0]; return mx >= r[0] && mx < r[2] && my >= r[1] && my < r[3]; }
    /** Topmost panel under the cursor wins; returns the row action, or TRUE when only the panel background was hit. */
    private Object hit(double mx, double my) {
        for (int i = hits.size() - 1; i >= 0; i--) {
            if (hits.get(i)[1] != null || !inR(hits.get(i), mx, my)) continue;
            for (int j = i - 1; j >= 0 && hits.get(j)[1] != null; j--) if (inR(hits.get(j), mx, my)) return hits.get(j)[1];
            return Boolean.TRUE;
        }
        return null;
    }

    private void slide(Setting.Num n, double mx) {
        for (Object[] h : hits) if (h[1] == n) {
            float[] r = (float[]) h[0];
            float sx = r[0] + 4, sw = r[2] - r[0] - 8;
            n.set(n.min + (n.max - n.min) * Math.max(0, Math.min(1, (mx - sx) / sw)));
            Config.markDirty();
        }
    }

    private void bar(float sw, int mx, int my) {
        String help = "Drag to move  ·  Corner / scroll to resize  ·  Right-click: settings";
        float hw = R.width(help, 7, false) + 20 + BW * 3 + 16, bx = sw / 2 - hw / 2;
        R.glass(bx, 6, bx + hw, 28, 11, 0.85f);
        R.text(help, bx + 10, 13.5f, 0xFFC8C8D8, 7, false);
        resetX = bx + hw - BW * 2 - 8; resetY = 8; doneX = bx + hw - BW - 4; doneY = 8;
        button("Done", doneX, doneY, mx, my, true);
        button("Reset all", resetX, resetY, mx, my, false);
        modsX = resetX - BW - 4;
        button(listOpen ? "Close list" : "Modules", modsX, 8, mx, my, false);
    }

    private void button(String s, float x, float y, int mx, int my, boolean primary) {
        boolean hv = mx >= x && mx < x + BW && my >= y && my < y + BH;
        if (primary) {
            R.glow(x, y, x + BW, y + BH, 9, 8, R.a(Modules.accent(), hv ? 110 : 60));
            R.round(x, y, x + BW, y + BH, 9, R.a(Modules.accent(), hv ? 255 : 225));
            R.center(s, x + BW / 2, y + 5.5f, 0xFF0A0A0F, 8, true);
        } else {
            R.glass(x, y, x + BW, y + BH, 9, hv ? 0.9f : 0.7f);
            R.center(s, x + BW / 2, y + 5.5f, 0xFFF4F4FA, 8, true);
        }
    }

    private HudElement at(double mx, double my) {
        for (int i = Hud.ALL.size() - 1; i >= 0; i--) {
            HudElement e = Hud.ALL.get(i);
            if (!e.module.on()) continue;
            float x = e.x(width), y = e.y(height);
            if (mx >= x - 2 && mx <= x + e.w * e.scale + 2 && my >= y - 2 && my <= y + e.h * e.scale + 2) return e;
        }
        return null;
    }
    private static boolean in(double mx, double my, float x, float y) { return mx >= x && mx < x + BW && my >= y && my < y + BH; }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && drag == null && in(mx, my, doneX, doneY)) { close(); return true; }
        if (button == 0 && drag == null && in(mx, my, modsX, 8)) { listOpen = !listOpen; return true; }
        if (button == 0 && in(mx, my, resetX, resetY)) { Hud.ALL.forEach(HudElement::reset); Config.markDirty(); return true; }
        Object h = hit(mx, my);
        if (h != null) {
            if (button == 0 && h instanceof Runnable r) r.run();
            else if (button == 0 && h instanceof Setting.Num n) { popDrag = n; slide(n, mx); }
            else if (button == 1 && pop != null && h instanceof Runnable) { /* right-click inside popover: ignore */ }
            return true;
        }
        if (pop != null) { pop = null; if (button != 1) return true; }
        // resize handle of the hovered element
        if (button == 0 && hover != null) {
            float x = hover.x(width), y = hover.y(height), w = hover.w * hover.scale, hh = hover.h * hover.scale;
            if (mx >= x + w - 2 && mx <= x + w + 6 && my >= y + hh - 2 && my <= y + hh + 6) {
                sizing = hover; sizeW0 = x; sizeH0 = y; return true;
            }
        }
        HudElement e = at(mx, my);
        if (e == null) return false;
        if (button == 1) { pop = e; popX = (float) mx + 6; popY = (float) my; return true; }
        if (button != 0) return false;
        drag = e;
        offX = mx - e.x(width); offY = my - e.y(height);
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (popDrag != null) { slide(popDrag, mx); return true; }
        if (sizing != null) {
            // keep the top-left corner fixed, scale to the cursor
            float s = (float) Math.max((mx - sizeW0) / sizing.w, (my - sizeH0) / sizing.h);
            sizing.scale = Math.max(0.5f, Math.min(2.5f, Math.round(s * 20) / 20f));
            float fw = Math.max(1, width - sizing.w * sizing.scale);
            sizing.fx = Math.max(0, Math.min(1, sizeW0 / fw));
            sizing.setY(sizeH0, height);
            return true;
        }
        if (drag == null) return false;
        float w = drag.w * drag.scale, h = drag.h * drag.scale;
        float x = (float) (mx - offX), y = (float) (my - offY);
        snapX = -1; snapY = -1;
        float t = 4;
        float cx = x + w / 2, cy = y + h / 2;
        if (Math.abs(cx - width / 2f) < t) { x = width / 2f - w / 2; snapX = width / 2f; }
        if (Math.abs(cy - height / 2f) < t) { y = height / 2f - h / 2; snapY = height / 2f; }
        if (Math.abs(x - 2) < t) { x = 2; snapX = 2; }
        if (Math.abs(x + w - (width - 2)) < t) { x = width - 2 - w; snapX = width - 2; }
        if (Math.abs(y - 2) < t) { y = 2; snapY = 2; }
        if (Math.abs(y + h - (height - 2)) < t) { y = height - 2 - h; snapY = height - 2; }
        for (HudElement o : Hud.ALL) {
            if (o == drag || !o.module.on()) continue;
            float ox = o.x(width), oy = o.y(height), ow = o.w * o.scale, oh = o.h * o.scale;
            if (Math.abs(x - ox) < t) { x = ox; snapX = ox; }
            if (Math.abs(y - (oy + oh + 3)) < t) { y = oy + oh + 3; snapY = oy + oh + 1.5f; }
            if (Math.abs(x + w - (ox + ow)) < t) { x = ox + ow - w; snapX = ox + ow; }
        }
        float fw = Math.max(1, width - w), fh = Math.max(1, height - h);
        drag.fx = Math.max(0, Math.min(1, x / fw));
        drag.setY(Math.max(0, Math.min(fh, y)), height);
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (drag != null || sizing != null || popDrag != null) { drag = null; sizing = null; popDrag = null; snapX = snapY = -1; Config.markDirty(); }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        if (listOpen && mx >= PX && mx < PX + PW && my >= PY && my < height - 8 && pop == null) { listScroll -= (float) v * 15; return true; }
        HudElement e = at(mx, my);
        if (e == null) return false;
        e.scale = Math.max(0.5f, Math.min(2.5f, Math.round((e.scale + (float) Math.signum(v) * 0.05f) * 20) / 20f));
        Config.markDirty();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE && pop != null) { pop = null; return true; }
        if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_RIGHT_SHIFT) { close(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void close() { Config.save(); client.setScreen(parent); }
}
