package gg.poison.legacy;

import gg.poison.legacy.config.ConfigManager;
import gg.poison.legacy.hud.Notifications;
import gg.poison.legacy.knife.KnifeAnimator;
import gg.poison.legacy.module.Modules;
import gg.poison.legacy.music.MusicPlayer;
import gg.poison.legacy.render.WorldFx;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.input.Keyboard;

public class PoisonLegacy implements ClientModInitializer {
    public static final Logger LOG = LogManager.getLogger("XX CLIENT");
    // default keys (no vanilla 1.8.9 conflicts): RShift menu, R flip, I inspect, Z zoom, [ ] \ music
    private static final int[] KEYS = { Keyboard.KEY_RSHIFT, Keyboard.KEY_R, Keyboard.KEY_I, Keyboard.KEY_LBRACKET, Keyboard.KEY_RBRACKET, Keyboard.KEY_BACKSLASH };
    private static final boolean[] DOWN = new boolean[KEYS.length];
    private static int lastSlot = -1;
    private static float lastAutoFlip, zoomCur = 1f;
    private static long lastFrame = System.nanoTime();
    private static boolean joined;
    private static final java.util.Set<gg.poison.legacy.module.Module> KEY_DOWN = new java.util.HashSet<gg.poison.legacy.module.Module>();

    @Override
    public void onInitializeClient() {
        ConfigManager.load();
        MusicPlayer.scan();
        LOG.info("XX 1.7.10 client initialised: {} modules, {} tracks", Modules.ALL.size(), MusicPlayer.count());
    }

    private static float now() { return System.nanoTime() / 1_000_000_000f; }

    private static boolean pressed(int i) {
        boolean d = Keyboard.isKeyDown(KEYS[i]);
        boolean edge = d && !DOWN[i];
        DOWN[i] = d;
        return edge;
    }

    private static float savedGamma = -1;

    /** Called at the end of every client tick. */
    public static void tick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        ConfigManager.tick();
        // Fullbright: lift gamma while on, restore the player's own value after
        if (Modules.FULLBRIGHT.on()) { if (savedGamma < 0) savedGamma = mc.options.gamma; mc.options.gamma = 12f; }
        else if (savedGamma >= 0) { mc.options.gamma = savedGamma; savedGamma = -1; }
        boolean inGame = mc.currentScreen == null;
        boolean[] e = new boolean[KEYS.length];
        for (int i = 0; i < KEYS.length; i++) e[i] = pressed(i) && inGame;
        if (e[0] && mc.field_3805 != null) mc.setScreen(new gg.poison.legacy.gui.XxScreen());
        // per-module keybinds (middle-click a module in the menu, then press a key)
        for (gg.poison.legacy.module.Module mod : Modules.ALL) {
            if (mod.key <= 0) continue;
            boolean down = inGame && Keyboard.isKeyDown(mod.key);
            if (down && !KEY_DOWN.contains(mod)) { mod.toggle(); Notifications.module(mod); ConfigManager.markDirty(); }
            if (down) KEY_DOWN.add(mod); else KEY_DOWN.remove(mod);
        }
        gg.poison.legacy.hud.MintHud.tickTps(mc);
        if (e[3]) MusicPlayer.prev();
        if (e[4]) MusicPlayer.next();
        if (e[5]) MusicPlayer.togglePause();
        if (!Modules.MUSIC_PLAYER.on() && MusicPlayer.current() != null && !MusicPlayer.isPaused()) MusicPlayer.stop();

        if (mc.field_3805 == null) { joined = false; return; }
        if (!joined) {
            joined = true;
            Notifications.push("XX CLIENT", "client loaded · Right Shift = menu", gg.poison.legacy.util.Theme.accent());
            if (Modules.MUSIC_PLAYER.on() && Modules.MUSIC_AUTOPLAY.get() && MusicPlayer.current() == null) MusicPlayer.next();
        }
        WorldFx.tick();
        ItemStack held = mc.field_3805.getMainHandStack();
        boolean sword = held != null && held.getItem() instanceof SwordItem;
        KnifeAnimator anim = KnifeAnimator.INSTANCE;
        anim.setIdle(Modules.KNIFE_IDLE.get());
        float spd = Modules.KNIFE_SPEED.f();
        if (e[1] && sword && Modules.BUTTERFLY.on()) anim.flipShow(now(), spd);
        if (e[2] && sword && Modules.BUTTERFLY.on()) anim.inspect(now(), spd);
        int slot = mc.field_3805.inventory.selectedSlot;
        if (slot != lastSlot) {
            if (lastSlot != -1 && sword && Modules.BUTTERFLY.on() && Modules.KNIFE_FLIP_SWAP.get() && !anim.busy(now())) anim.openFromClosed(now(), spd * 1.2f);
            lastSlot = slot;
        }
        float auto = Modules.KNIFE_AUTOFLIP.f();
        if (auto > 0 && sword && now() - lastAutoFlip > auto && !anim.busy(now())) { lastAutoFlip = now(); anim.flipShow(now(), spd); }
        if (Modules.TOGGLE_SPRINT.on() && inGame && mc.options.forwardKey.isPressed() && !mc.field_3805.isSneaking()
                && !mc.field_3805.isUsingItem() && mc.field_3805.getHungerManager().getFoodLevel() > 6 && !mc.field_3805.isSprinting())
            mc.field_3805.setSprinting(true);
    }

    public static boolean isZooming() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return Modules.ZOOM.on() && mc.currentScreen == null && Keyboard.isKeyDown(Keyboard.KEY_Z);
    }

    public static float zoomFactor() {
        long t = System.nanoTime();
        float dt = Math.min(0.1f, (t - lastFrame) / 1e9f);
        lastFrame = t;
        float target = isZooming() ? Modules.ZOOM_FACTOR.f() : 1f;
        if (Modules.ZOOM_SMOOTH.get()) zoomCur += (target - zoomCur) * (1 - (float) Math.exp(-dt * 14));
        else zoomCur = target;
        if (Math.abs(zoomCur - 1f) < 0.002f) zoomCur = 1f;
        return zoomCur;
    }
}
