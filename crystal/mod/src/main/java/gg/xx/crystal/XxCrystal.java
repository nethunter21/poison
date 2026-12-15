package gg.xx.crystal;

import gg.xx.crystal.config.Config;
import gg.xx.crystal.feature.Pops;
import gg.xx.crystal.feature.Visuals;
import gg.xx.crystal.gui.Menu;
import gg.xx.crystal.hud.Hud;
import gg.xx.crystal.module.Module;
import gg.xx.crystal.module.Modules;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

public class XxCrystal implements ClientModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("XX Crystal");
    public static KeyBinding MENU;
    private static final Map<Module, Boolean> HELD = new HashMap<>();

    @Override
    public void onInitializeClient() {
        Hud.ALL.size(); // load HUD elements before the config reads their positions
        Config.load();
        MENU = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.xxcrystal.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "key.categories.xxcrystal"));
        ClientTickEvents.END_CLIENT_TICK.register(XxCrystal::tick);
        net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.AFTER_ENTITIES.register(gg.xx.crystal.feature.Hitboxes::render);
        net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.LAST.register(gg.xx.crystal.render.MotionBlur::world);
        LOG.info("XX Crystal loaded ({} modules)", Modules.ALL.size());
    }

    private static void tick(MinecraftClient mc) {
        Pops.tick();
        Visuals.tick();
        Config.tick();
        while (MENU.wasPressed()) if (mc.currentScreen == null) mc.setScreen(new Menu());
        if (mc.currentScreen == null && mc.player != null) {
            long win = mc.getWindow().getHandle();
            for (Module m : Modules.ALL) {
                if (m.key < 0) continue;
                boolean down = InputUtil.isKeyPressed(win, m.key);
                if (down && !HELD.getOrDefault(m, false)) { m.toggle(); Config.markDirty(); }
                HELD.put(m, down);
            }
        }
    }
}
