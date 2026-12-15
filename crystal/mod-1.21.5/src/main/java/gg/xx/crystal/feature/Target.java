package gg.xx.crystal.feature;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.EntityHitResult;

/** Who you're fighting: last player you hit, else the one you look at, else the closest within 8 blocks. */
public final class Target {
    private static PlayerEntity last;
    private static long lastAt;

    public static void attacked(Entity e) { if (e instanceof PlayerEntity p) { last = p; lastAt = System.currentTimeMillis(); } }

    public static PlayerEntity get() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return null;
        if (last != null && (last.isRemoved() || last.getWorld() != mc.world || System.currentTimeMillis() - lastAt > 15000 || mc.player.distanceTo(last) > 24)) last = null;
        if (last != null) return last;
        if (mc.crosshairTarget instanceof EntityHitResult h && h.getEntity() instanceof PlayerEntity p) return p;
        PlayerEntity best = null;
        double bd = 64;
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player || p.isSpectator() || p.isInvisible()) continue;
            double d = p.squaredDistanceTo(mc.player);
            if (d < bd) { bd = d; best = p; }
        }
        return best;
    }

    private Target() {}
}
