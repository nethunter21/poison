package gg.xx.crystal.hud;

import gg.xx.crystal.config.Config;
import gg.xx.crystal.module.Modules;
import gg.xx.crystal.render.R;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Drag elements to move them, scroll to resize, right-click to reset. Snaps to edges and centre lines. */
public class HudEditor extends Screen {
    private final Screen parent;
    private HudElement drag, hover;
    private double offX, offY;
    private float snapX = -1, snapY = -1;
    private float doneX, doneY, resetX, resetY;
    private static final float BW = 56, BH = 18;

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

        hover = drag != null ? drag : at(mx, my);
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
            }
        }

        // help + buttons
        if (drag == null) bar(sw, mx, my);
    }

    private void bar(float sw, int mx, int my) {
        String help = "Drag to move  ·  Scroll to resize  ·  Right-click to reset";
        float hw = R.width(help, 7, false) + 20 + BW * 2 + 12, bx = sw / 2 - hw / 2;
        R.glass(bx, 6, bx + hw, 28, 11, 0.85f);
        R.text(help, bx + 10, 13.5f, 0xFFC8C8D8, 7, false);
        resetX = bx + hw - BW * 2 - 8; resetY = 8; doneX = bx + hw - BW - 4; doneY = 8;
        button("Done", doneX, doneY, mx, my, true);
        button("Reset all", resetX, resetY, mx, my, false);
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
        if (button == 0 && in(mx, my, doneX, doneY)) { close(); return true; }
        if (button == 0 && in(mx, my, resetX, resetY)) { Hud.ALL.forEach(HudElement::reset); Config.markDirty(); return true; }
        HudElement e = at(mx, my);
        if (e == null) return false;
        if (button == 1) { e.reset(); Config.markDirty(); return true; }
        drag = e;
        offX = mx - e.x(width); offY = my - e.y(height);
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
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
        // snap to other elements' edges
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
        if (drag != null) { drag = null; snapX = snapY = -1; Config.markDirty(); }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        HudElement e = at(mx, my);
        if (e == null) return false;
        e.scale = Math.max(0.5f, Math.min(2.5f, Math.round((e.scale + (float) Math.signum(v) * 0.05f) * 20) / 20f));
        Config.markDirty();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_RIGHT_SHIFT) { close(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void close() { Config.save(); client.setScreen(parent); }
}
