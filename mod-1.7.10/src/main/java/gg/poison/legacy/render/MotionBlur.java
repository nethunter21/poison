package gg.poison.legacy.render;

import gg.poison.legacy.module.Modules;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.nio.IntBuffer;

/**
 * Motion blur, Lunar/Badlion style but cleaner. Each frame (before the HUD, so the HUD stays sharp):
 *   accum = mix(current, accum, keep)   in a 16-bit accumulation buffer
 *   screen = accum
 * 16-bit accumulation means trails fade out completely (8-bit buffers leave "stuck" ghost pixels
 * and banding), and `keep` is converted per frame so the trail lasts the same time at any FPS.
 * Falls back to the classic 8-bit copy method when framebuffers are unavailable.
 */
public final class MotionBlur {
    private static int cur = -1, acc = -1, fbo = -1, texW, texH;
    private static boolean primed, fboOk = true;
    private static Object lastWorld;
    private static final IntBuffer VP = BufferUtils.createIntBuffer(16);

    private static int tex(int w, int h, int fmt) {
        int t = GL11.glGenTextures();
        Gl.bind(t);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, 0x812F);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, 0x812F);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, fmt, w, h, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (java.nio.ByteBuffer) null);
        return t;
    }

    private static void ensure(int w, int h) {
        if (cur != -1 && w == texW && h == texH) return;
        if (cur != -1) { GL11.glDeleteTextures(cur); GL11.glDeleteTextures(acc); }
        cur = tex(w, h, GL11.GL_RGBA8);
        acc = tex(w, h, GL11.GL_RGBA16);
        texW = w; texH = h; primed = false;
        if (fboOk) {
            try {
                int prev = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
                if (fbo == -1) fbo = GL30.glGenFramebuffers();
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
                GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, acc, 0);
                fboOk = GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) == GL30.GL_FRAMEBUFFER_COMPLETE;
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, prev);
            } catch (Throwable t) { fboOk = false; }
        }
    }

    /** Frame-rate independent "keep" factor: the trail decays by the same amount per second. */
    public static float keep(int fps) {
        float s = Modules.MB_STRENGTH.f();
        if (!Modules.MB_FPS_SCALE.get()) return s;
        double exp = 60.0 / Math.max(15, Math.min(1000, fps));
        return (float) Math.pow(s, exp);
    }

    private static void quad(float a) {
        Gl.color(1, 1, 1, a);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0, 0); GL11.glVertex2f(-1, -1);
        GL11.glTexCoord2f(1, 0); GL11.glVertex2f(1, -1);
        GL11.glTexCoord2f(1, 1); GL11.glVertex2f(1, 1);
        GL11.glTexCoord2f(0, 1); GL11.glVertex2f(-1, 1);
        GL11.glEnd();
    }

    public static void apply(int fps) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Modules.MOTION_BLUR.on() || mc.world == null) { primed = false; return; }
        if (mc.world != lastWorld) { lastWorld = mc.world; primed = false; }
        int w = Display.getWidth(), h = Display.getHeight();
        if (w <= 0 || h <= 0) return;
        ensure(w, h);
        float keep = keep(fps);

        GL11.glMatrixMode(GL11.GL_PROJECTION); GL11.glPushMatrix(); GL11.glLoadIdentity();
        GL11.glMatrixMode(GL11.GL_MODELVIEW); GL11.glPushMatrix(); GL11.glLoadIdentity();
        Gl.begin();
        Gl.depth(false, false);
        Gl.fog(false);

        if (fboOk) {
            // 1) grab this frame
            Gl.bind(cur);
            GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, w, h);
            // 2) accumulate in 16 bit
            int prev = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
            VP.clear();
            GL11.glGetInteger(GL11.GL_VIEWPORT, VP);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            GL11.glViewport(0, 0, w, h);
            quad(primed ? 1 - keep : 1);
            // 3) present
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, prev);
            GL11.glViewport(VP.get(0), VP.get(1), VP.get(2), VP.get(3));
            Gl.bind(acc);
            Gl.noBlend();
            quad(1);
        } else {
            // classic 8-bit method
            if (primed) { Gl.bind(cur); quad(keep); }
            Gl.bind(cur);
            GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, w, h);
        }
        primed = true;

        Gl.end();
        Gl.depth(true, true);
        GL11.glMatrixMode(GL11.GL_PROJECTION); GL11.glPopMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW); GL11.glPopMatrix();
    }

    /** Call on teleports / respawn so the old view doesn't smear into the new one. */
    public static void reset() { primed = false; }

    private MotionBlur() {}
}
