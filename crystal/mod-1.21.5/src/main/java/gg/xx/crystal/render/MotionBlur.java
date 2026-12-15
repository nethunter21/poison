package gg.xx.crystal.render;

import gg.xx.crystal.module.Modules;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/**
 * Motion blur, two modes, both applied at the end of world rendering (hand and HUD stay sharp).
 *  smooth: per-pixel camera motion blur. Each pixel is reprojected through the depth buffer to where it was one
 *          60 Hz frame ago and blurred along that path. Same look at any frame rate, no ghosting.
 *  trails: the classic Lunar/Badlion frame-accumulation look.
 */
public final class MotionBlur {
    private static SimpleFramebuffer copy;
    private static final int HIST = 64;
    private static final long[] hTime = new long[HIST];
    private static final Matrix4f[] hMat = new Matrix4f[HIST];
    private static final Vec3d[] hCam = new Vec3d[HIST];
    private static int hHead, hCount;
    private static Object hWorld;

    public static boolean smooth() { return Modules.MB_MODE.is("smooth"); }

    public static void world(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Modules.MOTION_BLUR.on() || mc.world == null) { hCount = 0; primed = false; return; }
        if (!smooth()) { hCount = 0; trails(mc); return; }
        primed = false;
        if (mc.world != hWorld) { hWorld = mc.world; hCount = 0; }
        long now = System.nanoTime();
        Matrix4f vp = new Matrix4f(ctx.projectionMatrix()).mul(ctx.positionMatrix());
        Vec3d cam = ctx.camera().getPos();

        long target = 16_666_667L;
        int best = -1; long bestAge = 0;
        for (int i = 0; i < hCount; i++) {
            int k = Math.floorMod(hHead - 1 - i, HIST);
            long age = now - hTime[k];
            if (age <= 0) continue;
            best = k; bestAge = age;
            if (age >= target) break;
        }
        hHead = (hHead + 1) % HIST;
        int slot = Math.floorMod(hHead - 1, HIST);
        hTime[slot] = now; hMat[slot] = vp; hCam[slot] = cam;
        hCount = Math.min(HIST, hCount + 1);
        if (best < 0 || bestAge > 250_000_000L) return;
        if (cam.squaredDistanceTo(hCam[best]) > 100) return;

        Vec3d d = cam.subtract(hCam[best]);
        Matrix4f reproj = new Matrix4f(hMat[best]).translate((float) d.x, (float) d.y, (float) d.z).mul(new Matrix4f(vp).invert());
        float strength = Modules.MB_STRENGTH.f() * 2.2f * (float) (target / (double) Math.max(bestAge, 1_000_000L));

        Framebuffer main = mc.getFramebuffer();
        int w = main.textureWidth, h = main.textureHeight;
        if (main.getColorAttachment() == null || main.getDepthAttachment() == null) return;
        copy = Pass.fit(copy, "mblur", w, h, true);
        Pass.copy(main.getColorAttachment(), copy.getColorAttachment(), w, h);
        copy.copyDepthFrom(main);
        Pass.run(main.getColorAttachment(), Pass.MBLUR, p -> {
            p.bindSampler("Sampler0", copy.getColorAttachment());
            p.bindSampler("Sampler1", copy.getDepthAttachment());
            p.setUniform("Reproj", reproj);
            p.setUniform("Strength", strength);
            p.setUniform("TexelSize", 1f / w, 1f / h);
        });
    }

    // ---------------------------------------------------------------- trails
    private static SimpleFramebuffer accA, accB;
    private static boolean primed;
    private static Object lastWorld;

    public static float keep(int fps) {
        float s = Modules.MB_STRENGTH.f();
        return (float) Math.pow(s, 60.0 / Math.max(15, Math.min(1000, fps)));
    }

    private static void trails(MinecraftClient mc) {
        if (mc.world != lastWorld) { lastWorld = mc.world; primed = false; }
        Framebuffer main = mc.getFramebuffer();
        int w = main.textureWidth, h = main.textureHeight;
        if (main.getColorAttachment() == null) return;
        if (accA == null || accA.textureWidth != w || accA.textureHeight != h) primed = false;
        accA = Pass.fit(accA, "trailA", w, h, false);
        accB = Pass.fit(accB, "trailB", w, h, false);
        if (!primed) {
            Pass.copy(main.getColorAttachment(), accA.getColorAttachment(), w, h);
            primed = true;
            return;
        }
        float k = keep(mc.getCurrentFps());
        SimpleFramebuffer a = accA, b = accB;
        Pass.run(b.getColorAttachment(), Pass.MIX, p -> {
            p.bindSampler("Sampler0", main.getColorAttachment());
            p.bindSampler("Sampler1", a.getColorAttachment());
            p.setUniform("Keep", k);
        });
        Pass.copy(b.getColorAttachment(), main.getColorAttachment(), w, h);
        accA = b; accB = a;
    }

    /** On 1.21.5 both modes run at the end of the world pass (see world()). */
    public static void apply(DrawContext ctx) { }

    public static void reset() { primed = false; hCount = 0; }

    private MotionBlur() {}
}
