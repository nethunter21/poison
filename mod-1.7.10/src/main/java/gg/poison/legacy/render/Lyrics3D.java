package gg.poison.legacy.render;

import gg.poison.legacy.module.Modules;
import gg.poison.legacy.music.Lyrics;
import gg.poison.legacy.music.MusicPlayer;
import gg.poison.legacy.util.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.EntityRenderDispatcher;

import java.util.ArrayList;
import java.util.List;

/**
 * The current lyric line as big glowing text floating in the world in front of you.
 * Words light up one by one with the song. Any script the font covers (Latin, Cyrillic, Greek).
 */
public final class Lyrics3D {
    private static Lyrics.Line shown;
    private static long shownAt;
    private static double ax, ay, az;
    private static boolean anchored;
    private static long last = System.nanoTime();

    public static void render(MinecraftClient mc, EntityRenderDispatcher d, double cx, double cy, double cz, double px, double py, double pz) {
        long nowNs = System.nanoTime();
        float dt = Math.min(0.1f, (nowNs - last) / 1e9f);
        last = nowNs;
        if (!Modules.LYRICS.on() || !Modules.LYRICS_3D.get() || MusicPlayer.current() == null || MusicPlayer.isPaused()) { shown = null; anchored = false; return; }
        Lyrics.Line l = MusicPlayer.lyric();
        if (l == null) { shown = null; return; }
        if (l != shown) { shown = l; shownAt = System.currentTimeMillis(); }

        // anchor: 7 blocks ahead at eye level + 1, drifting lazily after you so it never jitters
        double yaw = Math.toRadians(mc.field_3805.yaw);
        double tx = px - Math.sin(yaw) * 7, ty = py + mc.field_3805.getEyeHeight() + 1.1, tz = pz + Math.cos(yaw) * 7;
        if (!anchored) { ax = tx; ay = ty; az = tz; anchored = true; }
        float k = Math.min(1, dt * 1.2f);
        ax += (tx - ax) * k; ay += (ty - ay) * k; az += (tz - az) * k;

        Lyrics.Line next = MusicPlayer.lyricAt(1);
        double pos = MusicPlayer.position();
        double span = next != null ? Math.max(0.6, next.time - l.time) : 4;
        double prog = Math.max(0, Math.min(1, (pos - l.time) / (span * 0.8)));
        float in = Math.min(1, (System.currentTimeMillis() - shownAt) / 250f);

        String[] words = l.text.split("\\s+");
        float size = 20, maxW = 300;
        TtfFont f = TtfFont.BIG;
        float space = f.width(" ", size);
        List<List<String>> rows = new ArrayList<List<String>>();
        List<String> row = new ArrayList<String>();
        float rw = 0;
        for (String w : words) {
            float ww = f.width(w, size);
            if (!row.isEmpty() && rw + space + ww > maxW) { rows.add(row); row = new ArrayList<String>(); rw = 0; }
            rw += (row.isEmpty() ? 0 : space) + ww;
            row.add(w);
        }
        if (!row.isEmpty()) rows.add(row);
        int lit = (int) Math.ceil(prog * words.length);

        Gl.push();
        Gl.translate(ax - cx, ay - cy + (1 - in) * -0.25, az - cz);
        Gl.rotate(-d.yaw, 0, 1, 0);
        Gl.rotate(d.pitch, 1, 0, 0);
        float s = 0.028f * Modules.LYRICS_SIZE.f() * (0.92f + 0.08f * in);
        Gl.scale(-s, -s, s);
        boolean fog = org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_FOG);
        Gl.depth(false, false);
        Gl.fog(false);
        float lh = f.height(size) * 0.95f, y0 = -rows.size() * lh / 2f;
        int accent = Theme.accent(), idx = 0;
        int a = (int) (255 * in);
        for (int r = 0; r < rows.size(); r++) {
            List<String> rr = rows.get(r);
            float w = -space;
            for (String wd : rr) w += space + f.width(wd, size);
            float x = -w / 2f, y = y0 + r * lh;
            for (String wd : rr) {
                boolean on = idx++ < lit;
                if (on) f.drawGlow(wd, x, y, Gfx.alpha(accent, (int) (a * 0.9f)), size);
                f.draw(wd, x, y, on ? Gfx.alpha(0xFFFFFF, a) : Gfx.alpha(0xFFFFFF, (int) (a * 0.32f)), size);
                x += f.width(wd, size) + space;
            }
        }
        if (fog) Gl.fog(true);
        Gl.depth(true, true);
        Gl.pop();
    }

    private Lyrics3D() {}
}
