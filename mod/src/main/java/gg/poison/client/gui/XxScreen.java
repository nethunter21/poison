package gg.poison.client.gui;

import gg.poison.client.config.ConfigManager;
import gg.poison.client.cosmetics.Wardrobe;
import gg.poison.client.render.FxTextures;
import gg.poison.client.render.G2D;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** XX Client menu screen for 1.21.4 (Right Shift). All layout/logic lives in the shared Menu. */
public class XxScreen extends Screen {
    private final ModernUi ui = new ModernUi();
    private final Menu menu = new Menu(ui);

    public XxScreen() { super(Text.literal("XX Client")); }

    private static float k() { return (float) (2.0 / MinecraftClient.getInstance().getWindow().getScaleFactor()); }

    @Override public boolean shouldPause() { return false; }
    @Override public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) { }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        float k = k();
        ui.ctx = ctx;
        ctx.getMatrices().push();
        ctx.getMatrices().scale(k, k, 1);
        menu.render(width / k, height / k, (int) (mouseX / k), (int) (mouseY / k));
        ctx.getMatrices().pop();
        ui.ctx = null;
    }

    @Override public boolean mouseClicked(double x, double y, int b) { float k = k(); menu.click((int) (x / k), (int) (y / k), b); return true; }
    @Override public boolean mouseDragged(double x, double y, int b, double dx, double dy) { float k = k(); menu.drag((int) (x / k), (int) (y / k)); return true; }
    @Override public boolean mouseReleased(double x, double y, int b) { menu.release(); return true; }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { menu.scroll((float) v); return true; }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (menu.key('\0', key, key == GLFW.GLFW_KEY_ESCAPE, key == GLFW.GLFW_KEY_BACKSPACE, key == GLFW.GLFW_KEY_RIGHT_SHIFT)) close();
        return true;
    }

    @Override
    public boolean charTyped(char chr, int mods) {
        menu.key(chr, -2, false, false, false);
        return true;
    }

    @Override
    public void removed() { ConfigManager.save(); }

    static final class ModernUi extends Ui {
        DrawContext ctx;
        private final List<Identifier> textures = new ArrayList<>();

        private VertexConsumerProvider vcp() { return ((gg.poison.client.mixin.DrawContextAccessor) ctx).poison$vertexConsumers(); }
        private Matrix4f m() { return ctx.getMatrices().peek().getPositionMatrix(); }

        public void rect(float x1, float y1, float x2, float y2, int c) { G2D.rect(ctx, x1, y1, x2, y2, c); }
        public void grad(float x1, float y1, float x2, float y2, int tl, int tr, int br, int bl) { G2D.quad(ctx, x1, y1, x2, y2, tl, tr, br, bl); }

        /** Nine-slice draw of a radial texture (same technique as the legacy clients). */
        private void nine(Identifier tex, float x1, float y1, float x2, float y2, float b, int col) {
            if ((col >>> 24) == 0) return;
            if (x2 - x1 < 2 * b) { float mm = (x1 + x2) / 2; x1 = mm - b; x2 = mm + b; }
            if (y2 - y1 < 2 * b) { float mm = (y1 + y2) / 2; y1 = mm - b; y2 = mm + b; }
            FxTextures.ensure();
            float[] xs = { x1, x1 + b, x2 - b, x2 }, ys = { y1, y1 + b, y2 - b, y2 }, us = { 0, 0.5f, 0.5f, 1 };
            VertexConsumer vc = vcp().getBuffer(RenderLayer.getGuiTextured(tex));
            Matrix4f m = m();
            for (int j = 0; j < 3; j++) for (int i = 0; i < 3; i++) {
                vc.vertex(m, xs[i], ys[j], 0).texture(us[i], us[j]).color(col);
                vc.vertex(m, xs[i], ys[j + 1], 0).texture(us[i], us[j + 1]).color(col);
                vc.vertex(m, xs[i + 1], ys[j + 1], 0).texture(us[i + 1], us[j + 1]).color(col);
                vc.vertex(m, xs[i + 1], ys[j], 0).texture(us[i + 1], us[j]).color(col);
            }
        }
        public void round(float x1, float y1, float x2, float y2, float r, int c) {
            r = Math.max(0.01f, Math.min(r, Math.min(x2 - x1, y2 - y1) / 2f));
            nine(FxTextures.DISC, x1, y1, x2, y2, r, c);
        }
        public void glow(float x1, float y1, float x2, float y2, float r, float size, int c) {
            if (size <= 0) return;
            float inset = Math.min(r, Math.min(x2 - x1, y2 - y1) / 2f), b = size + inset;
            nine(FxTextures.GLOW, x1 + inset - b, y1 + inset - b, x2 - inset + b, y2 - inset + b, b, c);
        }
        public void blob(float cx, float cy, float r, int c) { nine(FxTextures.GLOW, cx - r, cy - r, cx + r, cy + r, r, c); }

        public void text(String s, float x, float y, int c, float size, boolean bold) {
            var ms = ctx.getMatrices();
            ms.push();
            ms.translate(x, y, 0);
            float sc = size / 8f;
            ms.scale(sc, sc, 1);
            ctx.drawText(MinecraftClient.getInstance().textRenderer, G2D.t(s, bold ? G2D.INTER_BOLD : G2D.INTER), 0, 0, c, false);
            ms.pop();
        }
        public float width(String s, float size, boolean bold) { return G2D.fw(s, bold) * size / 8f; }

        public int texture(int[] argb, int w, int h) {
            NativeImage img = new NativeImage(w, h, false);
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) img.setColorArgb(x, y, argb[y * w + x]);
            Identifier id = Identifier.of("poison", "thumb/" + textures.size());
            MinecraftClient.getInstance().getTextureManager().registerTexture(id, new NativeImageBackedTexture(img));
            textures.add(id);
            return textures.size() - 1;
        }
        public void image(int handle, float x, float y, float w, float h, int tint) {
            if (handle < 0 || handle >= textures.size()) return;
            VertexConsumer vc = vcp().getBuffer(RenderLayer.getGuiTextured(textures.get(handle)));
            Matrix4f m = m();
            vc.vertex(m, x, y, 0).texture(0, 0).color(tint);
            vc.vertex(m, x, y + h, 0).texture(0, 1).color(tint);
            vc.vertex(m, x + w, y + h, 0).texture(1, 1).color(tint);
            vc.vertex(m, x + w, y, 0).texture(1, 0).color(tint);
        }
        public void scissor(float x1, float y1, float x2, float y2) { ctx.enableScissor((int) x1, (int) y1, (int) x2, (int) y2); }
        public void noScissor() { ctx.disableScissor(); }

        public void player(float x, float y, float height, float yaw, float pitch) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null) return;
            LivingEntity e = mc.player;
            float size = height / 1.9f;
            float by = e.bodyYaw, ey = e.getYaw(), ep = e.getPitch(), phy = e.prevHeadYaw, hy = e.headYaw, pby = e.prevBodyYaw;
            e.bodyYaw = e.prevBodyYaw = 180 + yaw;
            e.setYaw(180 + yaw);
            e.setPitch(0);
            e.headYaw = e.prevHeadYaw = 180 + yaw;
            Quaternionf q = new Quaternionf().rotateZ((float) Math.PI);
            Quaternionf q2 = new Quaternionf().rotateX(pitch * 0.017453292f);
            q.mul(q2);
            Wardrobe.preview = true;
            float sc = e.getScale();
            InventoryScreen.drawEntity(ctx, x, y - size * 0.95f, size / sc, new Vector3f(0, e.getHeight() / 2f + 0.0625f * sc, 0), q, q2, e);
            Wardrobe.preview = false;
            e.bodyYaw = by; e.prevBodyYaw = pby; e.setYaw(ey); e.setPitch(ep); e.prevHeadYaw = phy; e.headYaw = hy;
        }

        public String keyName(int key) { return InputUtil.fromKeyCode(key, 0).getLocalizedText().getString(); }
        public void sound() { MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK.value(), 1.7f, 0.25f)); }
        public void save() { ConfigManager.markDirty(); }
        public void close() { MinecraftClient.getInstance().setScreen(null); }
        public String version() { return "1.21.4"; }
    }
}
