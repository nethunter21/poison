package gg.xx.crystal.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import gg.xx.crystal.XxCrystal;
import gg.xx.crystal.hud.Hud;
import gg.xx.crystal.hud.HudElement;
import gg.xx.crystal.module.Module;
import gg.xx.crystal.module.Modules;
import gg.xx.crystal.module.Setting;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * config/xxcrystal.json holds modules, keybinds and HUD layout. The XX Crystal launcher writes
 * xxcrystal-launcher.json in the game folder; when its stamp is newer it is applied on startup.
 */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("xxcrystal.json");
    private static final Path LAUNCHER = FabricLoader.getInstance().getGameDir().resolve("xxcrystal-launcher.json");
    private static String stamp = "";
    private static boolean dirty;
    private static long last;

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                JsonObject root = JsonParser.parseString(Files.readString(FILE, StandardCharsets.UTF_8)).getAsJsonObject();
                if (root.has("launcherStamp")) stamp = root.get("launcherStamp").getAsString();
                apply(root.getAsJsonObject("modules"), "settings");
                if (root.has("hud")) for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("hud").entrySet()) {
                    HudElement h = Hud.byId(e.getKey());
                    if (h == null || !e.getValue().isJsonArray()) continue;
                    JsonArray a = e.getValue().getAsJsonArray();
                    h.fx = a.get(0).getAsFloat(); h.fy = a.get(1).getAsFloat(); h.scale = a.get(2).getAsFloat();
                }
            }
        } catch (Exception ex) {
            XxCrystal.LOG.warn("Could not read xxcrystal.json, using defaults", ex);
        }
        importLauncher();
        save();
    }

    private static void importLauncher() {
        try {
            if (!Files.exists(LAUNCHER)) return;
            JsonObject cfg = JsonParser.parseString(Files.readString(LAUNCHER, StandardCharsets.UTF_8)).getAsJsonObject();
            String s = cfg.has("exported") ? cfg.get("exported").getAsString() : "";
            if (s.isEmpty() || s.equals(stamp)) return;
            stamp = s;
            apply(cfg.getAsJsonObject("modules"), "s");
            XxCrystal.LOG.info("Applied launcher settings ({})", s);
        } catch (Exception ex) {
            XxCrystal.LOG.warn("Could not import launcher settings", ex);
        }
    }

    private static void apply(JsonObject modules, String key) {
        if (modules == null) return;
        for (Module m : Modules.ALL) {
            if (!modules.has(m.id) || !modules.get(m.id).isJsonObject()) continue;
            JsonObject o = modules.getAsJsonObject(m.id);
            if (o.has("on")) m.setEnabled(o.get("on").getAsBoolean());
            if (o.has("key") && o.get("key").isJsonPrimitive()) m.key = o.get("key").getAsInt();
            if (o.has(key) && o.get(key).isJsonObject()) {
                JsonObject s = o.getAsJsonObject(key);
                for (Setting<?> set : m.settings) if (s.has(set.id)) set.fromJson(s.get(set.id));
            }
        }
    }

    public static void markDirty() { dirty = true; }
    public static void tick() { if (dirty && System.currentTimeMillis() - last > 1000) save(); }

    public static void save() {
        dirty = false;
        last = System.currentTimeMillis();
        JsonObject root = new JsonObject();
        root.addProperty("schema", 1);
        root.addProperty("launcherStamp", stamp);
        JsonObject mods = new JsonObject();
        for (Module m : Modules.ALL) {
            JsonObject o = new JsonObject();
            o.addProperty("on", m.on());
            o.addProperty("key", m.key);
            JsonObject s = new JsonObject();
            for (Setting<?> set : m.settings) { JsonElement j = set.toJson(); if (j != null) s.add(set.id, j); }
            o.add("settings", s);
            mods.add(m.id, o);
        }
        root.add("modules", mods);
        JsonObject hud = new JsonObject();
        for (HudElement h : Hud.ALL) {
            JsonArray a = new JsonArray();
            a.add(h.fx); a.add(h.fy); a.add(h.scale);
            hud.add(h.id, a);
        }
        root.add("hud", hud);
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(root), StandardCharsets.UTF_8);
        } catch (Exception ex) {
            XxCrystal.LOG.warn("Could not save xxcrystal.json", ex);
        }
    }

    private Config() {}
}
