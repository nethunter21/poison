package gg.xx.crystal.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;

import java.util.OptionalInt;
import java.util.function.Consumer;

/** Full-screen shader passes for the post effects (1.21.5 GPU API). */
public final class Pass {
    private static RenderPipeline.Builder base(String n) {
        return RenderPipeline.builder()
                .withLocation(Identifier.of("xxcrystal", "pipeline/" + n))
                .withVertexShader(Identifier.of("xxcrystal", "core/fs"))
                .withFragmentShader(Identifier.of("xxcrystal", "core/" + n))
                .withSampler("Sampler0")
                .withoutBlend().withDepthWrite(false).withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withCull(false)
                .withVertexFormat(VertexFormats.POSITION, VertexFormat.DrawMode.QUADS);
    }
    public static final RenderPipeline KAWASE = base("kawase").withUniform("HalfPixel", UniformType.VEC2).withUniform("Up", UniformType.FLOAT).build();
    public static final RenderPipeline MBLUR = base("mblur").withSampler("Sampler1").withUniform("Reproj", UniformType.MATRIX4X4)
            .withUniform("Strength", UniformType.FLOAT).withUniform("TexelSize", UniformType.VEC2).build();
    public static final RenderPipeline MIX = base("mix").withSampler("Sampler1").withUniform("Keep", UniformType.FLOAT).build();

    /** Draw a full-screen quad into `target` with the pipeline; `setup` binds samplers and uniforms. */
    public static void run(GpuTexture target, RenderPipeline p, Consumer<RenderPass> setup) {
        RenderSystem.ShapeIndexBuffer idx = RenderSystem.getSequentialBuffer(VertexFormat.DrawMode.QUADS);
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(target, OptionalInt.empty())) {
            pass.setPipeline(p);
            setup.accept(pass);
            pass.setVertexBuffer(0, RenderSystem.getQuadVertexBuffer());
            pass.setIndexBuffer(idx.getIndexBuffer(6), idx.getIndexType());
            pass.drawIndexed(0, 6);
        }
    }

    public static void copy(GpuTexture src, GpuTexture dst, int w, int h) {
        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(src, dst, 0, 0, 0, 0, 0, w, h);
    }

    /** (Re)create a linear-filtered buffer of the given size. */
    public static SimpleFramebuffer fit(SimpleFramebuffer fb, String name, int w, int h, boolean depth) {
        w = Math.max(1, w); h = Math.max(1, h);
        if (fb == null) fb = new SimpleFramebuffer("xxcrystal_" + name, w, h, depth);
        else if (fb.textureWidth != w || fb.textureHeight != h) fb.resize(w, h);
        fb.setFilter(FilterMode.LINEAR);
        return fb;
    }

    private Pass() {}
}
