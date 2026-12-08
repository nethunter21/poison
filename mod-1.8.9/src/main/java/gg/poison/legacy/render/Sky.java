package gg.poison.legacy.render;

import gg.poison.legacy.module.Modules;
import gg.poison.legacy.util.Theme;
import org.lwjgl.opengl.GL11;

/**
 * Custom animated skybox: a procedural equirectangular texture (built off-thread by SkyGen)
 * on one dome around the camera. ~1.2k vertices per frame, no shaders, no per-frame allocation.
 */
public final class Sky {
    private static String builtKey = "", buildingKey = "";
    private static volatile int[] ready;
    private static volatile String readyKey;
    private static int tex = -1;
    private static float spin;
    private static long last = System.nanoTime();

    private static int skyAccent() { return Modules.THEME_MODE.is("rainbow") ? 0xFF4DFFB4 : Theme.accent(); }
    private static String key() { return Modules.SKY_STYLE.get() + "/" + Integer.toHexString(skyAccent()) + "/" + Modules.SKY_STARS.get(); }

    /** True once a sky texture for the current settings exists (until then vanilla sky renders). */
    public static boolean active() {
        if (!Modules.SKYBOX.on()) return false;
        final String k = key();
        if (!k.equals(builtKey) && !k.equals(buildingKey)) {
            buildingKey = k;
            final String style = Modules.SKY_STYLE.get();
            final int accent = skyAccent();
            final boolean stars = Modules.SKY_STARS.get();
            Thread t = new Thread(new Runnable() { public void run() {
                int[] px = SkyGen.generate(style, accent, stars);
                ready = px; readyKey = k;
            } }, "POISON-sky");
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            t.start();
        }
        if (ready != null) {
            if (tex >= 0) GL11.glDeleteTextures(tex);
            tex = Gfx.upload(ready, SkyGen.W, SkyGen.H, true);
            builtKey = readyKey;
            ready = null;
        }
        return tex >= 0;
    }

    public static int horizon() { return SkyGen.horizon(Modules.SKY_STYLE.get()); }

    /** Draws the dome. The caller has the camera rotation (no translation) on the matrix stack. */
    public static void render() {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - last) / 1e9f);
        last = now;
        spin = (spin + dt * 0.35f * Modules.SKY_SPEED.f()) % 360f;
        Gl.push();
        Gl.rotate(spin, 0, 1, 0);
        Gl.fog(false);
        Gl.depth(false, false);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        Gl.bind(tex);
        GL11.glColor4f(1, 1, 1, 1);
        float r = 90;
        int lon = 48, lat = 24;
        GL11.glBegin(GL11.GL_QUADS);
        for (int j = 0; j < lat; j++) {
            double t0 = Math.PI * j / lat, t1 = Math.PI * (j + 1) / lat;
            float v0 = j / (float) lat, v1 = (j + 1) / (float) lat;
            for (int i = 0; i < lon; i++) {
                double p0 = Math.PI * 2 * i / lon, p1 = Math.PI * 2 * (i + 1) / lon;
                float u0 = i / (float) lon, u1 = (i + 1) / (float) lon;
                vtx(r, t0, p0, u0, v0); vtx(r, t1, p0, u0, v1); vtx(r, t1, p1, u1, v1); vtx(r, t0, p1, u1, v0);
            }
        }
        GL11.glEnd();
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        Gl.depth(true, true);
        Gl.fog(true);
        Gl.pop();
        Gl.end();
    }

    private static void vtx(float r, double theta, double phi, float u, float v) {
        double s = Math.sin(theta);
        GL11.glTexCoord2f(u, v);
        GL11.glVertex3d(Math.cos(phi) * s * r, Math.cos(theta) * r, Math.sin(phi) * s * r);
    }

    private Sky() {}
}
