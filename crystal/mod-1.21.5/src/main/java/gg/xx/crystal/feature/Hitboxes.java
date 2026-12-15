package gg.xx.crystal.feature;

import gg.xx.crystal.module.Modules;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Lunar-style hitbox outlines (crystals, enemy players, optional mobs) with a look-direction line. */
public final class Hitboxes {
    public static void render(WorldRenderContext ctx) {
        if (!Modules.HITBOX.on()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null || ctx.consumers() == null) return;
        MatrixStack ms = ctx.matrixStack() != null ? ctx.matrixStack() : new MatrixStack();
        Vec3d cam = ctx.camera().getPos();
        float td = ctx.tickCounter().getTickProgress(false);
        double range = Modules.HB_RANGE.get();
        double r2 = range * range;
        PlayerEntity target = Modules.HB_TARGET.get() ? Target.get() : null;
        VertexConsumerProvider vcp = ctx.consumers();
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getLines());
        boolean any = false;
        for (Entity e : mc.world.getEntities()) {
            if (e.squaredDistanceTo(mc.player) > r2) continue;
            int c;
            if (e instanceof EndCrystalEntity) { if (!Modules.HB_CRYSTALS.get()) continue; c = Modules.HB_CRYSTAL_COLOR.get(); }
            else if (e instanceof PlayerEntity p) {
                if (!Modules.HB_PLAYERS.get() || p == mc.player || p.isInvisible() || p.isSpectator()) continue;
                c = p == target ? 0xFFFF4D6A : Modules.HB_PLAYER_COLOR.get();
            } else if (e instanceof LivingEntity && Modules.HB_MOBS.get()) { if (e.isInvisible()) continue; c = 0xFFFFD23F; }
            else continue;
            if (e == mc.getCameraEntity() && mc.options.getPerspective().isFirstPerson()) continue;
            double x = e.lastRenderX + (e.getX() - e.lastRenderX) * td - e.getX();
            double y = e.lastRenderY + (e.getY() - e.lastRenderY) * td - e.getY();
            double z = e.lastRenderZ + (e.getZ() - e.lastRenderZ) * td - e.getZ();
            Box b = e.getBoundingBox().offset(x - cam.x, y - cam.y, z - cam.z);
            float r = ((c >> 16) & 255) / 255f, g = ((c >> 8) & 255) / 255f, bl = (c & 255) / 255f;
            VertexRendering.drawBox(ms, vc, b, r, g, bl, 0.9f);
            if (e instanceof LivingEntity && Modules.HB_LOOK.get()) {
                Vec3d eye = new Vec3d((b.minX + b.maxX) / 2, b.minY + e.getStandingEyeHeight(), (b.minZ + b.maxZ) / 2);
                Vec3d look = e.getRotationVec(td).multiply(2);
                MatrixStack.Entry en = ms.peek();
                Vec3d n = look.normalize();
                vc.vertex(en, (float) eye.x, (float) eye.y, (float) eye.z).color(0xFF3DD6FF).normal(en, (float) n.x, (float) n.y, (float) n.z);
                vc.vertex(en, (float) (eye.x + look.x), (float) (eye.y + look.y), (float) (eye.z + look.z)).color(0xFF3DD6FF).normal(en, (float) n.x, (float) n.y, (float) n.z);
            }
            any = true;
        }
        if (any && vcp instanceof VertexConsumerProvider.Immediate imm) imm.draw(RenderLayer.getLines());
    }

    private Hitboxes() {}
}
