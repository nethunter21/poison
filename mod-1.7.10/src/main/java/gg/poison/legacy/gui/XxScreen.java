package gg.poison.legacy.gui;

import gg.poison.legacy.render.GlStateManager;
import gg.poison.legacy.config.ConfigManager;
import gg.poison.legacy.cosmetics.Wardrobe;
import gg.poison.legacy.render.Gfx;
import gg.poison.legacy.render.TtfFont;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.util.Window;
import com.mojang.blaze3d.platform.GLX;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;

/** XX Client menu screen for 1.8.9 (Right Shift). All layout/logic lives in the shared Menu. */
public class XxScreen extends Screen {
    private final Menu menu = new Menu(new LegacyUi());

    /** Draw at a fixed effective GUI scale of 2 so the menu looks the same at every GUI scale. */
    private static float k() { return 2f / new Window(MinecraftClient.getInstance(), MinecraftClient.getInstance().width, MinecraftClient.getInstance().height).getScaleFactor(); }

    @Override public void init() { Keyboard.enableRepeatEvents(true); }
    @Override public boolean shouldPauseGame() { return false; }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        float k = k();
        GlStateManager.pushMatrix();
        GlStateManager.scale(k, k, 1);
        menu.render(width / k, height / k, (int) (mouseX / k), (int) (mouseY / k));
        GlStateManager.popMatrix();
    }

    @Override
    public void handleMouse() {
        super.handleMouse();
        int w = Mouse.getEventDWheel();
        if (w != 0) menu.scroll(w > 0 ? 1 : -1);
    }

    @Override protected void mouseClicked(int x, int y, int b) { float k = k(); menu.click((int) (x / k), (int) (y / k), b); }
    @Override protected void mouseDragged(int x, int y, int b, long t) { float k = k(); menu.drag((int) (x / k), (int) (y / k)); }
    @Override protected void mouseReleased(int x, int y, int b) { menu.release(); }

    @Override
    protected void keyPressed(char chr, int key) {
        if (menu.key(chr, key, key == Keyboard.KEY_ESCAPE, key == Keyboard.KEY_BACK, key == Keyboard.KEY_RSHIFT)) client.setScreen(null);
    }

    @Override
    public void removed() {
        Keyboard.enableRepeatEvents(false);
        ConfigManager.save();
    }

    static final class LegacyUi extends Ui {
        public void rect(float x1, float y1, float x2, float y2, int c) { Gfx.rect(x1, y1, x2, y2, c); }
        public void grad(float x1, float y1, float x2, float y2, int tl, int tr, int br, int bl) { Gfx.quad(x1, y1, x2, y2, tl, tr, br, bl); }
        public void round(float x1, float y1, float x2, float y2, float r, int c) { Gfx.round(x1, y1, x2, y2, r, c); }
        public void glow(float x1, float y1, float x2, float y2, float r, float size, int c) { Gfx.glow(x1, y1, x2, y2, r, size, c); }
        public void blob(float cx, float cy, float r, int c) { Gfx.blob(cx, cy, r, c); }
        public void text(String s, float x, float y, int c, float size, boolean bold) { (bold ? TtfFont.BOLD : TtfFont.REGULAR).draw(s, x, y, c, size); }
        public float width(String s, float size, boolean bold) { return (bold ? TtfFont.BOLD : TtfFont.REGULAR).width(s, size); }
        public int texture(int[] argb, int w, int h) { return Gfx.upload(argb, w, h, true); }
        public void image(int tex, float x, float y, float w, float h, int tint) { Gfx.image(tex, x, y, w, h, tint); }
        public void scissor(float x1, float y1, float x2, float y2) {
            int dh = Display.getHeight();
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL11.glScissor((int) (x1 * 2), (int) (dh - y2 * 2), (int) Math.max(0, (x2 - x1) * 2), (int) Math.max(0, (y2 - y1) * 2));
        }
        public void noScissor() { GL11.glDisable(GL11.GL_SCISSOR_TEST); }
        public String keyName(int key) { return Keyboard.getKeyName(key); }
        public void sound() { MinecraftClient mc = MinecraftClient.getInstance(); if (mc.field_3805 != null) mc.field_3805.playSound("random.click", 0.25f, 1.7f); }
        public void save() { ConfigManager.markDirty(); }
        public void close() { MinecraftClient.getInstance().setScreen(null); }
        public String version() { return "1.7.10"; }

        public void player(float x, float y, float height, float yaw, float pitch) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.field_3805 == null) return;
            net.minecraft.entity.LivingEntity e = mc.field_3805;
            float size = height / 1.9f;
            org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL11.GL_COLOR_MATERIAL);
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, 120);
            GlStateManager.scale(-size, size, size);
            GlStateManager.rotate(180, 0, 0, 1);
            float by = e.bodyYaw, py = e.prevBodyYaw, ey = e.yaw, ep = e.pitch, hy = e.headYaw, phy = e.prevHeadYaw, pyw = e.prevYaw, ppt = e.prevPitch;
            GlStateManager.rotate(135, 0, 1, 0);
            DiffuseLighting.enableNormally();
            GlStateManager.rotate(-135, 0, 1, 0);
            GlStateManager.rotate(pitch, 1, 0, 0);
            GlStateManager.rotate(yaw, 0, 1, 0);
            e.bodyYaw = e.prevBodyYaw = 0; e.yaw = e.prevYaw = 0; e.pitch = e.prevPitch = 0; e.headYaw = e.prevHeadYaw = 0;
            // 1.7 players sit at eye level (like the inventory screen does)
            GlStateManager.translate(0, e.heightOffset, 0);
            Wardrobe.preview = true;
            EntityRenderDispatcher d = EntityRenderDispatcher.INSTANCE;
            d.yaw = 180;
            d.render(e, 0, 0, 0, 0, 1);
            Wardrobe.preview = false;
            e.bodyYaw = by; e.prevBodyYaw = py; e.yaw = ey; e.pitch = ep; e.headYaw = hy; e.prevHeadYaw = phy; e.prevYaw = pyw; e.prevPitch = ppt;
            GlStateManager.popMatrix();
            DiffuseLighting.disable();
            org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL12.GL_RESCALE_NORMAL);
            org.lwjgl.opengl.GL13.glActiveTexture(GLX.lightmapTextureUnit);
            org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_TEXTURE_2D);
            org.lwjgl.opengl.GL13.glActiveTexture(GLX.textureUnit);
        }
    }
}
