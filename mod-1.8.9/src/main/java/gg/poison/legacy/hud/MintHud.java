package gg.poison.legacy.hud;

import gg.poison.legacy.module.Module;
import gg.poison.legacy.module.Modules;
import gg.poison.legacy.music.Lyrics;
import gg.poison.legacy.music.MusicPlayer;
import gg.poison.legacy.render.Gfx;
import gg.poison.legacy.render.Gl;
import gg.poison.legacy.render.TtfFont;
import gg.poison.legacy.util.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import org.lwjgl.input.Keyboard;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * "Mint" HUD for the legacy clients: the same layout as 1.21.4 (info bar, lyrics pill, music card
 * with spinning vinyl, keybinds, slim custom hotbar), drawn with anti-aliased shapes and Inter.
 */
public final class MintHud {
    static final int PANEL = 0xE6080808, PANEL_SOFT = 0xCC0B0B0B, WHITE = 0xFFFFFFFF, GRAY = 0xFF9A9A9A;
    private static final SimpleDateFormat CLOCK = new SimpleDateFormat("HH:mm");
    static final float FS = 7.4f; // text size used by the mint pills
    private static float vinyl;
    private static long tpsWorld = -1, tpsAt;
    private static float tps = 20;

    // ------------------------------------------------------------------ text helpers
    static float fw(String s, boolean bold) { return (bold ? TtfFont.BOLD : TtfFont.REGULAR).width(s, FS); }
    static void ft(String s, float x, float y, int c, boolean bold) { (bold ? TtfFont.BOLD : TtfFont.REGULAR).draw(s, x, y, c, FS); }

    public static void tickTps(MinecraftClient mc) {
        if (mc.world == null) { tpsWorld = -1; return; }
        long now = System.currentTimeMillis(), wt = mc.world.getLastUpdateTime();
        if (tpsWorld < 0) { tpsWorld = wt; tpsAt = now; return; }
        if (now - tpsAt >= 2000) {
            float measured = (wt - tpsWorld) / ((now - tpsAt) / 1000f);
            tps = Math.max(0, Math.min(20, tps * 0.5f + measured * 0.5f));
            tpsWorld = wt; tpsAt = now;
        }
    }

    public static void render(MinecraftClient mc, int sw, int sh, float dt, float g) {
        float y = 4;
        if (Modules.INFO_BAR.on()) y = infoBar(mc, sw, y, g) + 4;
        if (Modules.LYRICS.on() && MusicPlayer.current() != null && !MusicPlayer.isPaused()) y = lyricsPill(sw, y) + 4;
        if (Modules.MUSIC_CARD.on() && MusicPlayer.current() != null) musicCard(sw, y, dt);
        if (Modules.KEYBINDS_HUD.on()) keybinds(4, sh * 0.36f, g);
    }

    // ------------------------------------------------------------------ top bar
    private static float infoBar(MinecraftClient mc, int sw, float y, float g) {
        PlayerListEntry e = mc.getNetworkHandler() != null && mc.player != null ? mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid()) : null;
        String server = serverName(mc);
        String[][] items = {
            { "wifi", (e != null ? e.getLatency() : 0) + " ms" },
            { "cloud", server },
            { "gauge", Math.round(tps) + " TPS" },
            { "user", mc.player != null ? mc.player.getGameProfile().getName() : "" },
            { "clock", CLOCK.format(new Date()) },
        };
        float ic = 7, gap = 2.5f, sep = 7, h = 13;
        float w = 8 + ic + sep;
        for (String[] it : items) w += ic + gap + fw(it[1], true) + sep;
        w = w - sep + 6;
        float x = sw / 2f - w / 2f;
        Gfx.glow(x, y, x + w, y + h, h / 2, 8, Gfx.alpha(Theme.accent(), (int) (70 * Math.min(1.5f, g))));
        Gfx.pill(x, y, x + w, y + h, PANEL);
        float cx = x + 6;
        Gfx.icon("logo", cx, y + 3, ic, Theme.accent());
        cx += ic + sep;
        for (String[] it : items) {
            Gfx.icon(it[0], cx, y + 3, ic, Theme.accent());
            cx += ic + gap;
            ft(it[1], cx, y + 2.6f, WHITE, true);
            cx += fw(it[1], true) + sep;
        }
        return y + h;
    }

    static String serverName(MinecraftClient mc) {
        if (mc.isInSingleplayer()) return "singleplayer";
        if (mc.getCurrentServerEntry() != null) return mc.getCurrentServerEntry().address;
        try {
            java.net.SocketAddress a = mc.getNetworkHandler().getClientConnection().getAddress();
            if (a instanceof java.net.InetSocketAddress) {
                java.net.InetSocketAddress ia = (java.net.InetSocketAddress) a;
                return ia.getHostString() + (ia.getPort() == 25565 ? "" : ":" + ia.getPort());
            }
        } catch (Exception ignored) { }
        return "server";
    }

    // ------------------------------------------------------------------ lyrics
    private static float lyricsPill(int sw, float y) {
        Lyrics.Line l = MusicPlayer.lyric();
        String text = l != null ? l.text : MusicPlayer.current() + "  ·  " + MusicPlayer.artist();
        float h = 13, w = fw(text, true) + 24;
        float x = sw / 2f - w / 2f;
        Gfx.pill(x, y, x + w, y + h, PANEL);
        float[] b = MusicPlayer.bands();
        for (int i = 0; i < 4; i++) {
            float bh = 2 + Math.min(1, b[i]) * 6;
            Gfx.round(x + 6 + i * 2.2f, y + 10 - bh, x + 7.4f + i * 2.2f, y + 10, 0.7f, Theme.accent());
        }
        ft(text, x + 18, y + 2.6f, WHITE, true);
        return y + h;
    }

    // ------------------------------------------------------------------ music card
    private static String time(double s) { int t = (int) Math.max(0, s); return (t / 60) + ":" + String.format("%02d", t % 60); }

    private static void musicCard(int sw, float y, float dt) {
        float w = 152, h = 46, x = sw / 2f - w / 2f;
        Gfx.round(x, y, x + w, y + h, 6, PANEL);
        if (!MusicPlayer.isPaused()) vinyl += dt * 140;
        Gl.push();
        Gl.translate(x + 4 + 19, y + 4 + 19, 0);
        Gl.rotate(vinyl % 360, 0, 0, 1);
        Gfx.icon("vinyl", -19, -19, 38, WHITE);
        Gl.pop();
        float tx = x + 48, tw = w - 54;
        ft(clip(MusicPlayer.current(), tw, true), tx, y + 4.5f, WHITE, true);
        ft(clip(MusicPlayer.artist(), tw, false), tx, y + 13.5f, GRAY, false);
        float cy = y + 23, mid = tx + tw / 2;
        Gfx.icon("prev", mid - 18, cy + 2, 7, 0xFFCFCFCF);
        Gfx.round(mid - 5, cy, mid + 6, cy + 11, 2.5f, Gfx.alpha(Theme.accent(), 70));
        Gfx.icon(MusicPlayer.isPaused() ? "play" : "pause", mid - 3, cy + 2, 7, Theme.accent());
        Gfx.icon("next", mid + 12, cy + 2, 7, 0xFFCFCFCF);
        double pos = MusicPlayer.position(), dur = MusicPlayer.duration();
        float py = y + 38;
        TtfFont.REGULAR.draw(time(pos), tx, py - 2.6f, GRAY, 5.2f);
        String total = dur > 0 ? time(dur) : "--:--";
        TtfFont.REGULAR.draw(total, x + w - 6 - TtfFont.REGULAR.width(total, 5.2f), py - 2.6f, GRAY, 5.2f);
        float bx1 = tx + 16, bx2 = x + w - 22;
        Gfx.pill(bx1, py, bx2, py + 2, 0x40FFFFFF);
        float f = dur > 0 ? (float) Math.min(1, pos / dur) : 0;
        if (f > 0.01f) Gfx.pill(bx1, py, bx1 + (bx2 - bx1) * f, py + 2, Theme.accent());
    }

    static String clip(String s, float maxW, boolean bold) {
        if (s == null) return "";
        if (fw(s, bold) <= maxW) return s;
        while (s.length() > 1 && fw(s + "…", bold) > maxW) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    // ------------------------------------------------------------------ keybinds
    private static void keybinds(float x, float y, float g) {
        List<Module> bound = new ArrayList<Module>();
        for (Module m : Modules.ALL) if (m.key > 0) bound.add(m);
        float h = 12;
        float hw = fw("Keybinds", true) + 24;
        Gfx.pill(x, y, x + hw, y + h, PANEL);
        ft("Keybinds", x + 6, y + 2.2f, WHITE, true);
        Gfx.round(x + hw - 14, y + 2, x + hw - 4, y + 10, 2, Gfx.alpha(Theme.accent(), 60));
        Gfx.icon("keyboard", x + hw - 13, y + 2, 8, Theme.accent());
        y += h + 3;
        for (Module m : bound) {
            String key = keyName(m.key);
            float nw = fw(m.name, false) + 12;
            if (m.on()) Gfx.glow(x, y, x + nw, y + h, h / 2, 6, Gfx.alpha(Theme.accent(), (int) (60 * Math.min(1.5f, g))));
            Gfx.pill(x, y, x + nw, y + h, PANEL);
            ft(m.name, x + 6, y + 2.2f, m.on() ? WHITE : GRAY, false);
            float kx = x + nw + 2, kw = Math.max(h, fw(key, true) + 8);
            Gfx.pill(kx, y, kx + kw, y + h, PANEL);
            ft(key, kx + kw / 2 - fw(key, true) / 2, y + 2.2f, m.on() ? Theme.accent() : WHITE, true);
            y += h + 2;
        }
    }

    public static String keyName(int key) {
        String s = Keyboard.getKeyName(key);
        if (s == null) return "?";
        if (s.equals("LBRACKET")) return "[";
        if (s.equals("RBRACKET")) return "]";
        return s.length() > 6 ? s.substring(0, 6) : s;
    }

    // ------------------------------------------------------------------ hotbar
    public static void hotbar(MinecraftClient mc, int sw, int sh) {
        PlayerEntity p = mc.player;
        if (p == null || mc.interactionManager == null || p.isSpectator()) return;
        float slot = 20, gap = 1, pad = 2;
        float w = 9 * slot + 8 * gap + pad * 2, h = slot + pad * 2;
        float x = (int) (sw / 2f - w / 2f), y = sh - h - 3;
        Gfx.round(x, y, x + w, y + h, 5, PANEL_SOFT);
        int sel = p.inventory.selectedSlot;
        for (int i = 0; i < 9; i++) {
            float sx = x + pad + i * (slot + gap), sy = y + pad;
            if (i == sel) {
                Gfx.glow(sx, sy, sx + slot, sy + slot, 4, 6, Gfx.alpha(Theme.accent(), 110));
                Gfx.round(sx, sy, sx + slot, sy + slot, 4, Theme.accent());
                Gfx.round(sx + 1, sy + 1, sx + slot - 1, sy + slot - 1, 3.5f, 0xFF15201B);
            } else Gfx.round(sx, sy, sx + slot, sy + slot, 4, 0x55141414);
        }
        // armor box (no offhand before 1.9)
        float ax = x + w + 4, aw = 4 * slot + 3 * gap + pad * 2;
        Gfx.round(ax, y, ax + aw, y + h, 5, PANEL_SOFT);
        // health + hunger
        float by = y - 10, half = (w - 4) / 2;
        float hp = p.getHealth(), max = Math.max(1, p.getMaxHealth()), abs = p.getAbsorption();
        bar(x, by, x + half, by + 8, hp / max, 0xFFEC2F5B, abs > 0 ? Math.min(1, abs / max) : 0, String.valueOf((int) Math.ceil(hp + abs)));
        int food = p.getHungerManager().getFoodLevel();
        bar(x + half + 4, by, x + w, by + 8, food / 20f, 0xFFE9A13A, 0, String.valueOf(food));
        if (p.getAir() < 300) bar(x + half + 4, by - 6, x + w, by - 3, Math.max(0, p.getAir()) / 300f, 0xFF5BC0FF, 0, null);
        boolean inv = false;
        if (Modules.HOTBAR_INV.get()) for (int i = 9; i < 36 && !inv; i++) inv = p.inventory.main[i] != null;
        if (inv) {
            Gfx.round(1, sh - 3 * 13 - 7, 3 + 9 * 13 + 1, sh - 2, 4, PANEL_SOFT);
            for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
                Gfx.round(2.5f + col * 13, sh - 3 * 13 - 5.5f + row * 13, 2.5f + col * 13 + 12, sh - 3 * 13 - 5.5f + row * 13 + 12, 2, 0x14FFFFFF);
        }

        // items last, with GUI item lighting
        DiffuseLighting.enable();
        for (int i = 0; i < 9; i++) item(mc, p.inventory.main[i], x + pad + i * (slot + gap) + 2, y + pad + 2, 1);
        for (int i = 0; i < 4; i++) {
            ItemStack st = p.inventory.armor[3 - i];
            float sx = ax + pad + i * (slot + gap);
            item(mc, st, sx + 2, y + pad + 1, 1);
        }
        if (inv) for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            item(mc, p.inventory.main[9 + row * 9 + col], 3 + col * 13, sh - 3 * 13 - 5 + row * 13, 0.72f);
        DiffuseLighting.disable();
        for (int i = 0; i < 4; i++) {
            ItemStack st = p.inventory.armor[3 - i];
            if (st == null || !st.isDamageable()) continue;
            float sx = ax + pad + i * (slot + gap);
            float f = 1f - st.getDamage() / (float) st.getMaxDamage();
            Gfx.pill(sx + 3, y + h - 4, sx + slot - 3, y + h - 3, 0x40FFFFFF);
            Gfx.pill(sx + 3, y + h - 4, sx + 3 + (slot - 6) * f, y + h - 3, f > 0.25f ? Theme.accent() : 0xFFFF3B5C);
        }
    }

    private static void item(MinecraftClient mc, ItemStack st, float x, float y, float scale) {
        if (st == null) return;
        Gl.push();
        Gl.translate(x, y, 0);
        if (scale != 1) Gl.scale(scale, scale, 1);
        mc.getItemRenderer().renderInGuiWithOverrides(st, 0, 0);
        mc.getItemRenderer().renderGuiItemOverlay(mc.textRenderer, st, 0, 0);
        Gl.pop();
    }

    private static void bar(float x1, float y1, float x2, float y2, float f, int color, float extra, String label) {
        float r = (y2 - y1) / 2f;
        Gfx.round(x1, y1, x2, y2, r, 0xB0000000);
        float fx = x1 + (x2 - x1) * Math.max(0, Math.min(1, f));
        if (fx > x1 + 1) Gfx.round(x1, y1, fx, y2, r, color);
        if (extra > 0) Gfx.round(x1, y1, x1 + (x2 - x1) * extra, y1 + 2, 1, 0xFFFFD84D);
        if (label != null) TtfFont.BOLD.draw(label, (x1 + x2) / 2f - TtfFont.BOLD.width(label, 5) / 2f, y1 + 1.2f, WHITE, 5);
    }

    private MintHud() {}
}
