package gg.poison.client.cosmetics;

import gg.poison.client.render.PoisonLayers;
import net.minecraft.client.render.VertexConsumerProvider;
import org.joml.Matrix4f;

/** 1.21.4 backend: writes cosmetics geometry straight into two buffered render layers. */
public final class ModernPen extends Pen {
    public static final ModernPen INSTANCE = new ModernPen();
    private VertexConsumerProvider vcp;
    private Matrix4f pose;
    private float light = 1f;

    public void begin(VertexConsumerProvider vcp, Matrix4f pose, int packedLight) {
        reset();
        this.vcp = vcp;
        this.pose = pose;
        int block = (packedLight >> 4) & 0xF, sky = (packedLight >> 20) & 0xF;
        this.light = 0.35f + 0.65f * Math.max(block, sky) / 15f;
    }

    @Override
    protected void vertex(float x, float y, float z, int argb, boolean additive) {
        // fetch per vertex: switching layers in an Immediate provider ends the other layer's buffer
        if (additive) vcp.getBuffer(PoisonLayers.COSMETIC_GLOW).vertex(pose, x * 0.0625f, y * 0.0625f, z * 0.0625f).color(argb);
        else vcp.getBuffer(PoisonLayers.COSMETIC).vertex(pose, x * 0.0625f, y * 0.0625f, z * 0.0625f).color(light >= 0.999f ? argb : shade(argb, light));
    }
}
