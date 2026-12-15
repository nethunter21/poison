package gg.poison.legacy.cosmetics;

import gg.poison.legacy.module.Modules;
import gg.poison.legacy.music.MusicPlayer;
import gg.poison.legacy.util.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.model.BiPedModel;
import net.minecraft.client.render.model.ModelPart;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;

/** Glue between the version independent cosmetics and the 1.8.9 / 1.7.10 player renderer. */
public final class Wardrobe {
    private static final Cosmetics.Rig RIG = new Cosmetics.Rig();
    private static String capeLoaded;
    private static Identifier capeId;
    /** Menu preview can force a cosmetic regardless of the module toggle. */
    public static boolean preview;

    private static void copy(float[] d, ModelPart p) { d[0] = p.pivotX; d[1] = p.pivotY; d[2] = p.pivotZ; d[3] = p.posX; d[4] = p.posY; d[5] = p.posZ; }

    public static boolean active() { return Modules.COSMETICS.on() || preview; }

    /** Called at the end of LivingEntityRenderer.renderModel for YOUR OWN player only. */
    public static void render(LivingEntity e, Object model, float limbDistance, float age) {
        if (!active() || !(model instanceof BiPedModel)) return;
        BiPedModel m = (BiPedModel) model;
        Cosmetics.Rig r = RIG;
        copy(r.head, m.head);
        copy(r.body, m.body);
        r.t = System.nanoTime() / 1e9f;
        r.move = Math.min(1, limbDistance);
        r.beat = MusicPlayer.level();
        r.sneakY = e.isSneaking() ? 3.2f : 0;
        r.airborne = !e.onGround;
        r.vy = (float) e.velocityY;
        r.accent = Theme.accent();
        r.accent2 = Theme.accent2();
        LegacyPen p = LegacyPen.INSTANCE;
        p.reset();
        p.alpha = e.isInvisible() ? 0.15f : 1f;
        Cosmetics.render(p, r, Modules.COS_HAT.get(), Modules.COS_FACE.get(), Modules.COS_HALO.get(), Modules.COS_WINGS.get(), Modules.COS_BACK.get(), Modules.COS_AURA.get(), Modules.COS_PET.get());
        p.flush();
    }

    /** Cape texture for your own player, or null (vanilla behaviour). */
    public static Identifier cape() {
        if (!active()) return null;
        String id = Modules.COS_CAPE.get();
        if ("none".equals(id)) return null;
        if (!id.equals(capeLoaded)) {
            int[] px = CapeArt.make(id);
            NativeImageBackedTexture tex = new NativeImageBackedTexture(CapeArt.W, CapeArt.H);
            System.arraycopy(px, 0, tex.getPixels(), 0, px.length);
            tex.upload();
            Identifier nid = new Identifier("poison", "cape/" + id);
            MinecraftClient.getInstance().getTextureManager().loadTexture(nid, tex);
            if (capeId != null && !capeId.equals(nid)) MinecraftClient.getInstance().getTextureManager().close(capeId);
            capeId = nid;
            capeLoaded = id;
        }
        return capeId;
    }

    private Wardrobe() {}
}
