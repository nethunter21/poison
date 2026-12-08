package gg.poison.legacy.render;

import gg.poison.legacy.module.Modules;
import gg.poison.legacy.util.Theme;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import java.nio.FloatBuffer;

/**
 * Neon halo around your held item: the item is drawn a few times slightly enlarged behind itself
 * as a flat colour silhouette (texture alpha only, colour from GL_CONSTANT). Pure fixed-function GL,
 * so it costs a couple of extra item draws and works on any GPU.
 */
public final class ItemGlow {
    private static final FloatBuffer COL = BufferUtils.createFloatBuffer(4);
    public static final float[] SCALES = { 1.13f, 1.08f, 1.04f };

    public static void begin(int pass) {
        int c = Theme.accent();
        float a = Modules.ITEM_GLOW_AMOUNT.f() * (0.22f + pass * 0.08f);
        COL.clear();
        COL.put(((c >> 16) & 255) / 255f).put(((c >> 8) & 255) / 255f).put((c & 255) / 255f).put(a).flip();
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, GL13.GL_COMBINE);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_COMBINE_RGB, GL11.GL_REPLACE);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_SOURCE0_RGB, GL13.GL_CONSTANT);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_OPERAND0_RGB, GL11.GL_SRC_COLOR);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_COMBINE_ALPHA, GL11.GL_MODULATE);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_SOURCE0_ALPHA, GL11.GL_TEXTURE);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_OPERAND0_ALPHA, GL11.GL_SRC_ALPHA);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_SOURCE1_ALPHA, GL13.GL_CONSTANT);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_OPERAND1_ALPHA, GL11.GL_SRC_ALPHA);
        GL11.glTexEnv(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_COLOR, COL);
        Gl.depth(true, false);
        Gl.push();
        float s = SCALES[pass];
        Gl.scale(s, s, s);
    }

    public static void end() {
        Gl.pop();
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, GL11.GL_MODULATE);
        Gl.depth(true, true);
    }

    private ItemGlow() {}
}
