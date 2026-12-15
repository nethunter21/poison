package gg.poison.client.cosmetics;

import gg.poison.client.render.PoisonLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import org.joml.Matrix4f;

/** 1.21.4 backend: writes cosmetics geometry straight into two buffered render layers. */
public final class ModernPen extends Pen {
    public static final ModernPen INSTANCE = new ModernPen();
    private VertexConsumer solid, glowVc;
    private Matrix4f pose;
    private float light = 1f;

    public void begin(VertexConsumerProvider vcp, Matrix4f pose, int packedLight) {
        reset();
        this.solid = vcp.getBuffer(PoisonLayers.COSMETIC);
        this.glowVc = vcp.getBuffer(PoisonLayers.COSMETIC_GLOW);
        this.pose = pose;
        int block = (packedLight >> 4) & 0xF, sky = (packedLight >> 20) & 0xF;
        this.light = 0.35f + 0.65f * Math.max(block, sky) / 15f;
    }

    @Override
    protected void vertex(float x, float y, float z, int argb, boolean additive) {
        if (additive) glowVc.vertex(pose, x * 0.0625f, y * 0.0625f, z * 0.0625f).color(argb);
        else solid.vertex(pose, x * 0.0625f, y * 0.0625f, z * 0.0625f).color(light >= 0.999f ? argb : shade(argb, light));
    }
}
