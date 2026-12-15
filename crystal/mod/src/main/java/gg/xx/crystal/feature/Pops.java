package gg.xx.crystal.feature;

import gg.xx.crystal.module.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Totem pop tracker: the server tells every client when an entity pops a totem (entity status 35). */
public final class Pops {
    public static final class Entry { public String name; public int pops; public long last; }
    public static final Map<UUID, Entry> MAP = new HashMap<>();
    private static final Set<UUID> DEAD = new HashSet<>();
    private static Object world;

    public static int of(UUID id) { Entry e = MAP.get(id); return e == null ? 0 : e.pops; }
    public static Entry get(UUID id) { return MAP.get(id); }

    /** Main thread. */
    public static void onPop(Entity ent) {
        if (!Modules.POPS.on() || !(ent instanceof PlayerEntity p)) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        boolean self = p == mc.player;
        if (self && !Modules.POPS_SELF.get()) return;
        Entry e = MAP.computeIfAbsent(p.getUuid(), k -> new Entry());
        e.name = p.getName().getString();
        e.pops++;
        e.last = System.currentTimeMillis();
        DEAD.remove(p.getUuid());
        if (Modules.POPS_CHAT.get())
            chat(Text.literal(self ? "You" : e.name).styled(s -> s.withColor(TextColor.fromRgb(0xFFFFFF)).withBold(true))
                .append(Text.literal(" popped ").styled(s -> s.withColor(TextColor.fromRgb(0xA9A9C0)).withBold(false)))
                .append(Text.literal(e.pops + (e.pops == 1 ? " totem" : " totems")).styled(s -> s.withColor(TextColor.fromRgb(Modules.accent() & 0xFFFFFF)).withBold(true))));
        if (!self && Modules.POPS_SOUND.get())
            mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), 1.6f, 0.6f));
    }

    public static void tick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world != world) { world = mc.world; MAP.clear(); DEAD.clear(); }
        if (mc.world == null || !Modules.POPS.on()) return;
        for (PlayerEntity p : mc.world.getPlayers()) {
            UUID id = p.getUuid();
            if (p.isDead() || p.getHealth() <= 0) {
                if (DEAD.add(id)) {
                    KillFx.onDeath(p, MAP.containsKey(id));
                    Entry e = MAP.remove(id);
                    if (e != null && e.pops > 0 && Modules.POPS_DEATH.get()) {
                        boolean self = p == mc.player;
                        chat(Text.literal(self ? "You" : e.name).styled(s -> s.withColor(TextColor.fromRgb(0xFFFFFF)).withBold(true))
                            .append(Text.literal(" died after popping ").styled(s -> s.withColor(TextColor.fromRgb(0xA9A9C0)).withBold(false)))
                            .append(Text.literal(e.pops + (e.pops == 1 ? " totem" : " totems")).styled(s -> s.withColor(TextColor.fromRgb(0xFF4D6A)).withBold(true))));
                    }
                }
            } else DEAD.remove(id);
        }
    }

    public static void chat(Text body) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.inGameHud == null) return;
        MutableText prefix = Text.literal("◆ ").styled(s -> s.withColor(TextColor.fromRgb(Modules.accent() & 0xFFFFFF)))
            .append(Text.literal("XX ").styled(s -> s.withColor(TextColor.fromRgb(0xFFFFFF)).withBold(true)));
        mc.inGameHud.getChatHud().addMessage(prefix.append(body));
    }

    private Pops() {}
}
