package gg.poison.client.render;

import gg.poison.client.module.Modules;
import gg.poison.client.util.Colors;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import org.joml.Matrix4f;

/**
 * Custom animated sky: a procedural equirectangular texture (built off-thread by SkyGen)
 * on one dome. One draw call, no shaders of its own.
 */
public final class Sky {
    private static String builtKey = "", buildingKey = "";
    private static volatile int[] ready;
    private static volatile String readyKey;
    private static boolean has;
    private static float spin;
    private static long last = System.nanoTime();

    private static int skyAccent() { return Modules.THEME_MODE.is("rainbow") ? 0xFF4DFFB4 : Colors.accent(); }
    private static String key() { return Modules.SKY_STYLE.get() + "/" + Integer.toHexString(skyAccent()) + "/" + Modules.SKY_STARS.get(); }

    public static boolean active() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Modules.SKYBOX.on() || mc.world == null || mc.world.getRegistryKey() != net.minecraft.world.World.OVERWORLD) return false;
        String k = key();
        if (!k.equals(builtKey) && !k.equals(buildingKey)) {
            buildingKey = k;
            String style = Modules.SKY_STYLE.get();
            int accent = skyAccent();
            boolean stars = Modules.SKY_STARS.get();
            Thread t = new Thread(() -> { ready = SkyGen.generate(style, accent, stars); readyKey = k; }, "POISON-sky");
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            t.start();
        }
        if (ready != null) {
            FxTextures.setSky(ready, SkyGen.W, SkyGen.H);
            builtKey = readyKey;
            ready = null;
            has = true;
        }
        return has;
    }

    public static int horizon() { return SkyGen.horizon(Modules.SKY_STYLE.get()); }

    public static void render(VertexConsumerProvider.Immediate imm) {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - last) / 1e9f);
        last = now;
        spin = (spin + dt * 0.35f * Modules.SKY_SPEED.f()) % 360f;
        Matrix4f m = new Matrix4f().rotateY((float) Math.toRadians(spin));
        VertexConsumer vc = imm.getBuffer(PoisonLayers.SKY.apply(FxTextures.SKY));
        float r = 90;
        int lon = 48, lat = 24;
        for (int j = 0; j < lat; j++) {
            double t0 = Math.PI * j / lat, t1 = Math.PI * (j + 1) / lat;
            float v0 = j / (float) lat, v1 = (j + 1) / (float) lat;
            for (int i = 0; i < lon; i++) {
                double p0 = Math.PI * 2 * i / lon, p1 = Math.PI * 2 * (i + 1) / lon;
                float u0 = i / (float) lon, u1 = (i + 1) / (float) lon;
                vtx(vc, m, r, t0, p0, u0, v0); vtx(vc, m, r, t1, p0, u0, v1); vtx(vc, m, r, t1, p1, u1, v1); vtx(vc, m, r, t0, p1, u1, v0);
            }
        }
        imm.draw();
    }

    private static void vtx(VertexConsumer vc, Matrix4f m, float r, double theta, double phi, float u, float v) {
        double s = Math.sin(theta);
        vc.vertex(m, (float) (Math.cos(phi) * s * r), (float) (Math.cos(theta) * r), (float) (Math.sin(phi) * s * r)).texture(u, v).color(0xFFFFFFFF);
    }

    private Sky() {}
}
