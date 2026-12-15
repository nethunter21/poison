package gg.xx.crystal.feature;

import gg.xx.crystal.module.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;

/** Client-side lightning on player death. Uses negative entity ids so it can never clash with real entities. */
public final class KillFx {
    private static int nextId = -0x7000;

    public static void onDeath(PlayerEntity p, boolean fought) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Modules.KILL_FX.on() || mc.world == null || mc.player == null || p == mc.player) return;
        if (Modules.KILL_ONLY_TARGET.get() && !fought) return;
        if (p.squaredDistanceTo(mc.player) > 64 * 64) return;
        if (Modules.KILL_LIGHTNING.get()) {
            LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(mc.world, SpawnReason.TRIGGERED);
            if (bolt != null) {
                bolt.setId(nextId--);
                bolt.setCosmetic(true);
                bolt.refreshPositionAfterTeleport(p.getX(), p.getY(), p.getZ());
                bolt.setSilent(true);
                mc.world.addEntity(bolt);
            }
        }
        if (Modules.KILL_SOUND.get())
            mc.world.playSoundClient(p.getX(), p.getY(), p.getZ(), SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.WEATHER, 0.6f, 1.3f, false);
    }

    private KillFx() {}
}
