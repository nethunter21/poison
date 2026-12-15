package gg.xx.crystal.module;

import java.util.ArrayList;
import java.util.List;

import static gg.xx.crystal.module.Category.*;

/**
 * Every feature of XX Crystal. Ids are stable: they are shared with the launcher and the config file.
 * Only crystal-PvP useful, legit features: visuals, HUD, latency hiding for your own actions, performance.
 */
public final class Modules {
    public static final List<Module> ALL = new ArrayList<>();
    private static Module m(String id, String name, Category c, boolean on, String desc) { Module x = new Module(id, name, c, on, desc); ALL.add(x); return x; }

    // ---------------------------------------------------------------- CRYSTAL
    public static final Module POPS = m("pops", "Totem Pop Counter", CRYSTAL, true, "Counts every opponent's totem pops. Chat alerts, nametag counter, death summary.");
    public static final Setting.Bool POPS_CHAT = POPS.add(new Setting.Bool("chat", "Chat alerts", true));
    public static final Setting.Bool POPS_TAG = POPS.add(new Setting.Bool("nametag", "Pops on nametags", true));
    public static final Setting.Bool POPS_DEATH = POPS.add(new Setting.Bool("death", "Death summary", true));
    public static final Setting.Bool POPS_SELF = POPS.add(new Setting.Bool("self", "Count your own pops", true));
    public static final Setting.Bool POPS_SOUND = POPS.add(new Setting.Bool("sound", "Ding on enemy pop", false));
    public static final Module CRYSTAL_LOOK = m("crystallook", "Crystal Tweaks", CRYSTAL, false, "Smaller, calmer end crystals that are easier to read in a fight.");
    public static final Setting.Num CRYSTAL_SCALE = CRYSTAL_LOOK.add(new Setting.Num("scale", "Size", 0.75, 0.3, 1.5, 0.05, "x"));
    public static final Setting.Num CRYSTAL_SPIN = CRYSTAL_LOOK.add(new Setting.Num("spin", "Spin speed", 0.5, 0, 3, 0.05, "x"));
    public static final Setting.Bool CRYSTAL_BOUNCE = CRYSTAL_LOOK.add(new Setting.Bool("bounce", "Bounce", false));
    public static final Setting.Bool CRYSTAL_BASE = CRYSTAL_LOOK.add(new Setting.Bool("base", "Show bedrock base", true));
    public static final Module TOTEM_POP = m("totempop", "Totem Pop Animation", CRYSTAL, true, "Smaller or no totem pop animation and fewer totem particles, so pops don't cover your screen.");
    public static final Setting.Num TOTEM_SCALE = TOTEM_POP.add(new Setting.Num("scale", "Animation size", 0.45, 0, 1, 0.05, "x"));
    public static final Setting.Num TOTEM_PARTICLES = TOTEM_POP.add(new Setting.Num("particles", "Totem particles", 25, 0, 100, 5, "%"));
    public static final Setting.Num TOTEM_VOLUME = TOTEM_POP.add(new Setting.Num("volume", "Pop sound", 100, 0, 100, 5, "%"));
    public static final Module EXPLOSIONS = m("explosions", "Clean Explosions", CRYSTAL, true, "Thins out crystal and anchor explosion particles so you can see your target.");
    public static final Setting.Num EXPLOSION_PARTICLES = EXPLOSIONS.add(new Setting.Num("particles", "Explosion particles", 20, 0, 100, 5, "%"));
    public static final Setting.Bool EXPLOSION_BIG = EXPLOSIONS.add(new Setting.Bool("big", "Hide big explosion cloud", true));
    public static final Setting.Num EXPLOSION_VOLUME = EXPLOSIONS.add(new Setting.Num("volume", "Explosion sound", 70, 0, 100, 5, "%"));

    public static final Module KILL_FX = m("killfx", "Kill Effect", CRYSTAL, true, "Lightning strike and thunder when a player near you dies. Visual only.");
    public static final Setting.Bool KILL_LIGHTNING = KILL_FX.add(new Setting.Bool("lightning", "Lightning bolt", true));
    public static final Setting.Bool KILL_SOUND = KILL_FX.add(new Setting.Bool("sound", "Thunder sound", true));
    public static final Setting.Bool KILL_ONLY_TARGET = KILL_FX.add(new Setting.Bool("target", "Only players you fought", false));

    // ---------------------------------------------------------------- VISUALS
    public static final Module MOTION_BLUR = m("motionblur", "Motion Blur", VISUALS, false, "Real per-pixel camera motion blur (smooth) or classic Lunar-style trails. Hand and HUD stay sharp.");
    public static final Setting.Mode MB_MODE = MOTION_BLUR.add(new Setting.Mode("mode", "Mode", "smooth", "smooth", "trails"));
    public static final Setting.Num MB_STRENGTH = MOTION_BLUR.add(new Setting.Num("strength", "Strength", 0.5, 0.1, 0.9, 0.05));
    public static final Module HAND = m("hand", "Hand Items", VISUALS, true, "Move and resize what you hold. Lower the offhand so totems and shields don't block your view.");
    public static final Setting.Num MAIN_X = HAND.add(new Setting.Num("mx", "Main X", 0, -1, 1, 0.02));
    public static final Setting.Num MAIN_Y = HAND.add(new Setting.Num("my", "Main Y", 0, -1, 1, 0.02));
    public static final Setting.Num MAIN_Z = HAND.add(new Setting.Num("mz", "Main Z", 0, -1, 1, 0.02));
    public static final Setting.Num MAIN_SCALE = HAND.add(new Setting.Num("ms", "Main size", 1, 0.3, 1.5, 0.02, "x"));
    public static final Setting.Num OFF_X = HAND.add(new Setting.Num("ox", "Offhand X", 0, -1, 1, 0.02));
    public static final Setting.Num OFF_Y = HAND.add(new Setting.Num("oy", "Offhand Y", -0.12, -1, 1, 0.02));
    public static final Setting.Num OFF_Z = HAND.add(new Setting.Num("oz", "Offhand Z", 0, -1, 1, 0.02));
    public static final Setting.Num OFF_SCALE = HAND.add(new Setting.Num("os", "Offhand size", 0.8, 0.3, 1.5, 0.02, "x"));
    public static final Module LOW_FIRE = m("lowfire", "Low Fire", VISUALS, true, "Pushes the burning overlay down.");
    public static final Setting.Num LOW_FIRE_HEIGHT = LOW_FIRE.add(new Setting.Num("height", "Lower by", 0.35, 0, 0.6, 0.05));
    public static final Module HIT_COLOR = m("hitcolor", "Hit Color", VISUALS, false, "Custom colour for the hurt flash on players.");
    public static final Setting.Color HIT_COLOR_C = HIT_COLOR.add(new Setting.Color("color", "Colour", 0xFFB45CFF));
    public static final Setting.Num HIT_COLOR_A = HIT_COLOR.add(new Setting.Num("alpha", "Strength", 50, 10, 90, 5, "%"));
    public static final Module HURT_CAM = m("hurtcam", "Hurt Cam", VISUALS, true, "How much your screen shakes when you take damage.");
    public static final Setting.Num HURT_CAM_AMOUNT = HURT_CAM.add(new Setting.Num("amount", "Shake", 0, 0, 100, 5, "%"));
    public static final Module CLEAN_SCREEN = m("cleanscreen", "Clean Screen", VISUALS, true, "Removes screen clutter that does nothing for you in a fight.");
    public static final Setting.Bool CLEAN_PUMPKIN = CLEAN_SCREEN.add(new Setting.Bool("pumpkin", "No pumpkin overlay", true));
    public static final Setting.Bool CLEAN_VIGNETTE = CLEAN_SCREEN.add(new Setting.Bool("vignette", "No vignette", true));
    public static final Setting.Bool CLEAN_DISTORT = CLEAN_SCREEN.add(new Setting.Bool("distort", "No nausea / portal warp", true));
    public static final Setting.Bool CLEAN_FOG = CLEAN_SCREEN.add(new Setting.Bool("fog", "No distance fog", false));
    public static final Module FULLBRIGHT = m("fullbright", "Fullbright", VISUALS, false, "Brightness, not x-ray: lights up dark areas.");
    public static final Module HITBOX = m("hitbox", "Hitboxes", VISUALS, false, "Lunar-style hitboxes for end crystals and enemy players.");
    public static final Setting.Bool HB_CRYSTALS = HITBOX.add(new Setting.Bool("crystals", "End crystals", true));
    public static final Setting.Color HB_CRYSTAL_COLOR = HITBOX.add(new Setting.Color("crystalcolor", "Crystal colour", 0xFFB45CFF));
    public static final Setting.Bool HB_PLAYERS = HITBOX.add(new Setting.Bool("players", "Enemy players", true));
    public static final Setting.Color HB_PLAYER_COLOR = HITBOX.add(new Setting.Color("playercolor", "Player colour", 0xFFFFFFFF));
    public static final Setting.Bool HB_TARGET = HITBOX.add(new Setting.Bool("target", "Red box on target", true));
    public static final Setting.Bool HB_MOBS = HITBOX.add(new Setting.Bool("mobs", "Other mobs", false));
    public static final Setting.Bool HB_LOOK = HITBOX.add(new Setting.Bool("look", "Look direction line", true));
    public static final Setting.Num HB_RANGE = HITBOX.add(new Setting.Num("range", "Max distance", 32, 8, 96, 4, " blocks"));
    public static final Module SELF_NAMETAG = m("selfnametag", "3rd Person Nametag", VISUALS, false, "Shows your own nametag in third person (F5).");
    public static final Module CROSSHAIR = m("crosshair", "Crosshair", VISUALS, false, "Clean custom crosshair.");
    public static final Setting.Mode CROSS_STYLE = CROSSHAIR.add(new Setting.Mode("style", "Style", "cross", "cross", "dot", "circle", "plus-dot"));
    public static final Setting.Num CROSS_SIZE = CROSSHAIR.add(new Setting.Num("size", "Size", 5, 2, 12, 0.5));
    public static final Setting.Num CROSS_GAP = CROSSHAIR.add(new Setting.Num("gap", "Gap", 2, 0, 8, 0.5));
    public static final Setting.Num CROSS_THICK = CROSSHAIR.add(new Setting.Num("thick", "Thickness", 1, 0.5, 3, 0.5));
    public static final Setting.Color CROSS_COLOR = CROSSHAIR.add(new Setting.Color("color", "Colour", 0xFFFFFFFF));
    public static final Setting.Bool CROSS_OUTLINE = CROSSHAIR.add(new Setting.Bool("outline", "Outline", true));

    // ---------------------------------------------------------------- HUD (positions live in the HUD editor)
    public static final Module H_WATERMARK = m("h_watermark", "Watermark", HUD, true, "XX Crystal logo.");
    public static final Module H_FPS = m("h_fps", "FPS", HUD, true, "Frames per second.");
    public static final Module H_PING = m("h_ping", "Ping", HUD, true, "Your latency to the server.");
    public static final Module H_CPS = m("h_cps", "CPS", HUD, true, "Left and right clicks per second.");
    public static final Module H_COORDS = m("h_coords", "Coordinates", HUD, false, "XYZ and facing.");
    public static final Module H_ITEMS = m("h_items", "Item Counter", HUD, true, "How many totems, crystals, obsidian, anchors, glowstone, gapples, pearls and XP you have left.");
    public static final Setting.Bool ITEMS_TOTEM = H_ITEMS.add(new Setting.Bool("totem", "Totems", true));
    public static final Setting.Bool ITEMS_CRYSTAL = H_ITEMS.add(new Setting.Bool("crystal", "Crystals", true));
    public static final Setting.Bool ITEMS_OBBY = H_ITEMS.add(new Setting.Bool("obsidian", "Obsidian", true));
    public static final Setting.Bool ITEMS_ANCHOR = H_ITEMS.add(new Setting.Bool("anchor", "Anchors", true));
    public static final Setting.Bool ITEMS_GLOW = H_ITEMS.add(new Setting.Bool("glowstone", "Glowstone", true));
    public static final Setting.Bool ITEMS_GAPPLE = H_ITEMS.add(new Setting.Bool("gapple", "Golden apples", true));
    public static final Setting.Bool ITEMS_PEARL = H_ITEMS.add(new Setting.Bool("pearl", "Ender pearls", true));
    public static final Setting.Bool ITEMS_XP = H_ITEMS.add(new Setting.Bool("xp", "XP bottles", true));
    public static final Setting.Mode ITEMS_LAYOUT = H_ITEMS.add(new Setting.Mode("layout", "Layout", "column", "column", "row"));
    public static final Module H_ARMOR = m("h_armor", "Armor HUD", HUD, true, "Armor durability with colour warnings.");
    public static final Setting.Mode ARMOR_LAYOUT = H_ARMOR.add(new Setting.Mode("layout", "Layout", "row", "row", "column"));
    public static final Module H_EFFECTS = m("h_effects", "Potion Timers", HUD, true, "Active effects and time left.");
    public static final Module H_TARGET = m("h_target", "Target HUD", HUD, true, "The player you're fighting: health, absorption, armor, totem pops, distance, ping.");
    public static final Module H_POPLIST = m("h_poplist", "Pop List", HUD, true, "Totem pops of every nearby player.");
    public static final Module H_TOTEMWARN = m("h_totemwarn", "Totem Warning", HUD, true, "Big warning when your offhand has no totem or it's your last one.");
    public static final Setting.Num TOTEMWARN_AT = H_TOTEMWARN.add(new Setting.Num("at", "Warn at totems left", 1, 0, 5, 1));
    public static final Module H_KEYS = m("h_keys", "Keystrokes", HUD, false, "WASD, space and mouse buttons.");
    public static final Module H_CRYSTALS = m("h_crystals", "Crystal Speed", HUD, true, "Crystals you place and break per second.");
    public static final Module H_COOLDOWNS = m("h_cooldowns", "Cooldowns", HUD, true, "Pearl, wind charge, chorus fruit and shield cooldown bars.");
    public static final Module H_ARMORWARN = m("h_armorwarn", "Armor Alert", HUD, true, "Flashes when one of your armor pieces is about to break.");
    public static final Setting.Num ARMORWARN_AT = H_ARMORWARN.add(new Setting.Num("at", "Warn below", 15, 5, 50, 5, "%"));
    public static final Module H_CLOCK = m("h_clock", "Clock", HUD, false, "Real time.");
    public static final Module H_SPEED = m("h_speed", "Speed", HUD, false, "Blocks per second.");

    // ---------------------------------------------------------------- PERFORMANCE (+ the game-options page in the menu)
    public static final Module PARTICLE_LIMIT = m("particlelimit", "Particle Limiter", PERFORMANCE, true, "Drops a share of all particles. Big FPS win in crystal fights.");
    public static final Setting.Num PARTICLE_ALL = PARTICLE_LIMIT.add(new Setting.Num("all", "Keep particles", 60, 0, 100, 5, "%"));
    public static final Setting.Bool PARTICLE_BLOCK = PARTICLE_LIMIT.add(new Setting.Bool("block", "No block-break particles", true));
    public static final Module ITEM_LIMIT = m("itemlimit", "Dropped Item Limiter", PERFORMANCE, true, "Stops rendering dropped items far away. Huge FPS saver when someone dies and drops a whole kit.");
    public static final Setting.Num ITEM_DIST = ITEM_LIMIT.add(new Setting.Num("dist", "Render items within", 16, 4, 64, 2, " blocks"));
    public static final Module NO_DEATH_ANIM = m("nodeath", "Fast Corpses", PERFORMANCE, false, "Dead players disappear instantly instead of falling over.");

    // ---------------------------------------------------------------- CLIENT
    public static final Module THEME = m("theme", "Theme", CLIENT, true, "Colours of the menu and HUD.");
    public static final Setting.Mode THEME_MODE = THEME.add(new Setting.Mode("mode", "Theme", "amethyst", "amethyst", "ice", "toxic", "blood", "gold", "ocean", "sakura", "mono"));
    public static final Setting.Num HUD_BG = THEME.add(new Setting.Num("hudbg", "HUD background", 62, 0, 90, 5, "%"));
    public static final Setting.Bool HUD_BLUR = THEME.add(new Setting.Bool("hudblur", "Frosted HUD blur", true));
    public static final Setting.Bool HUD_SHADOW = THEME.add(new Setting.Bool("hudshadow", "HUD text shadow", true));

    /** [accent, accent2] */
    public static int[] colors() {
        switch (THEME_MODE.get()) {
            case "ice": return new int[] { 0xFF7DE3FF, 0xFF8C9BFF };
            case "toxic": return new int[] { 0xFF7CFF4D, 0xFF00E0B0 };
            case "blood": return new int[] { 0xFFFF3B5C, 0xFFFF8A3D };
            case "gold": return new int[] { 0xFFFFD23F, 0xFFFF8A00 };
            case "ocean": return new int[] { 0xFF2EC5FF, 0xFF3B6BFF };
            case "sakura": return new int[] { 0xFFFF8FC8, 0xFFFFC2E0 };
            case "mono": return new int[] { 0xFFF2F2F2, 0xFF9A9A9A };
            default: return new int[] { 0xFFB45CFF, 0xFFFF3DF0 };
        }
    }
    public static int accent() { return colors()[0]; }
    public static int accent2() { return colors()[1]; }

    public static Module byId(String id) { for (Module x : ALL) if (x.id.equals(id)) return x; return null; }

    private Modules() {}
}
