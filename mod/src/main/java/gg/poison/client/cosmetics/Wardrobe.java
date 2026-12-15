package gg.poison.client.cosmetics;

import gg.poison.client.module.Modules;
import gg.poison.client.music.MusicPlayer;
import gg.poison.client.util.Colors;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/** Glue between the version independent cosmetics and the 1.21.4 player renderer. */
public final class Wardrobe {
    private static final Cosmetics.Rig RIG = new Cosmetics.Rig();
    private static String capeLoaded;
    private static Identifier capeId;
    public static boolean preview;

    private static void copy(float[] d, ModelPart p) { d[0] = p.pivotX; d[1] = p.pivotY; d[2] = p.pivotZ; d[3] = p.pitch; d[4] = p.yaw; d[5] = p.roll; }

    public static boolean active() { return Modules.COSMETICS.on() || preview; }

    public static void render(Object model, MatrixStack matrices, VertexConsumerProvider vcp, int light, float limb, boolean invisible) {
        if (!active() || !(model instanceof BipedEntityModel<?> m)) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        Cosmetics.Rig r = RIG;
        copy(r.head, m.head);
        copy(r.body, m.body);
        r.t = System.nanoTime() / 1e9f;
        r.move = Math.min(1, limb);
        r.beat = MusicPlayer.level();
        r.sneakY = 0; // 1.21.4 moves the part pivots itself when sneaking
        r.airborne = mc.player != null && !mc.player.isOnGround();
        r.vy = mc.player != null ? (float) mc.player.getVelocity().y : 0;
        r.accent = Colors.accent();
        r.accent2 = Colors.accent2();
        ModernPen p = ModernPen.INSTANCE;
        p.begin(vcp, matrices.peek().getPositionMatrix(), light);
        p.alpha = invisible ? 0.15f : 1f;
        Cosmetics.render(p, r, Modules.COS_HAT.get(), Modules.COS_FACE.get(), Modules.COS_HALO.get(), Modules.COS_WINGS.get(), Modules.COS_BACK.get(), Modules.COS_AURA.get(), Modules.COS_PET.get());
    }

    public static Identifier cape() {
        if (!active()) return null;
        String id = Modules.COS_CAPE.get();
        if ("none".equals(id)) return null;
        if (!id.equals(capeLoaded)) {
            int[] px = CapeArt.make(id);
            NativeImage img = new NativeImage(CapeArt.W, CapeArt.H, false);
            for (int y = 0; y < CapeArt.H; y++) for (int x = 0; x < CapeArt.W; x++) img.setColorArgb(x, y, px[y * CapeArt.W + x]);
            Identifier nid = Identifier.of("poison", "cape/" + id);
            MinecraftClient.getInstance().getTextureManager().registerTexture(nid, new NativeImageBackedTexture(img));
            if (capeId != null && !capeId.equals(nid)) MinecraftClient.getInstance().getTextureManager().destroyTexture(capeId);
            capeId = nid;
            capeLoaded = id;
        }
        return capeId;
    }

    private Wardrobe() {}
}
