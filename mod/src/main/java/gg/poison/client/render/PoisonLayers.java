package gg.poison.client.render;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import net.minecraft.util.TriState;
import net.minecraft.util.Util;

import java.util.function.Function;

/** Textured render layers for the sky dome and soft additive glow sprites. */
public final class PoisonLayers extends RenderLayer {
    private PoisonLayers() { super("poison", VertexFormats.POSITION, VertexFormat.DrawMode.QUADS, 0, false, false, () -> {}, () -> {}); }

    /** Opaque-ish textured dome, no depth write, no cull. */
    public static final Function<Identifier, RenderLayer> SKY = Util.memoize(id -> of("poison_sky", VertexFormats.POSITION_TEXTURE_COLOR, VertexFormat.DrawMode.QUADS, 1536, false, false,
        MultiPhaseParameters.builder().program(POSITION_TEXTURE_COLOR_PROGRAM).texture(new Texture(id, TriState.TRUE, false))
            .transparency(TRANSLUCENT_TRANSPARENCY).writeMaskState(COLOR_MASK).cull(DISABLE_CULLING).build(false)));

    /** Additive textured sprites (soft glow halos / crisp discs), depth tested, no depth write. */
    public static final Function<Identifier, RenderLayer> GLOW = Util.memoize(id -> of("poison_glow", VertexFormats.POSITION_TEXTURE_COLOR, VertexFormat.DrawMode.QUADS, 8192, false, true,
        MultiPhaseParameters.builder().program(POSITION_TEXTURE_COLOR_PROGRAM).texture(new Texture(id, TriState.TRUE, false))
            .transparency(LIGHTNING_TRANSPARENCY).writeMaskState(COLOR_MASK).cull(DISABLE_CULLING).build(false)));

    /** Untextured cosmetics geometry: translucent, depth write, no cull. */
    public static final RenderLayer COSMETIC = of("poison_cosmetic", VertexFormats.POSITION_COLOR, VertexFormat.DrawMode.QUADS, 65536, false, true,
        MultiPhaseParameters.builder().program(POSITION_COLOR_PROGRAM).transparency(TRANSLUCENT_TRANSPARENCY).cull(DISABLE_CULLING).build(false));

    /** Emissive cosmetics glow: additive, depth tested, no depth write. */
    public static final RenderLayer COSMETIC_GLOW = of("poison_cosmetic_glow", VertexFormats.POSITION_COLOR, VertexFormat.DrawMode.QUADS, 65536, false, true,
        MultiPhaseParameters.builder().program(POSITION_COLOR_PROGRAM).transparency(LIGHTNING_TRANSPARENCY).writeMaskState(COLOR_MASK).cull(DISABLE_CULLING).build(false));
}
