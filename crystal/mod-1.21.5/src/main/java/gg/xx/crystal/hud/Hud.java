package gg.xx.crystal.hud;

import gg.xx.crystal.feature.Pops;
import gg.xx.crystal.feature.Stats;
import gg.xx.crystal.feature.Target;
import gg.xx.crystal.module.Modules;
import gg.xx.crystal.render.R;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** All HUD elements. Glass pills, Inter font, theme accent. */
public final class Hud {
    public static final List<HudElement> ALL = new ArrayList<>();
    private static final MinecraftClient MC = MinecraftClient.getInstance();
    private static final float PAD = 5, LINE = 13;

    public static HudElement byId(String id) { for (HudElement h : ALL) if (h.id.equals(id)) return h; return null; }

    // -------------------------------------------------------------- shared look
    static int bg() { return R.a(0x0B0B12, (int) (Modules.HUD_BG.f() / 100f * 255)); }
    static void panel(float w, float h) {
        float bg = Modules.HUD_BG.f() / 100f;
        if (bg <= 0) return;
        boolean blur = Modules.HUD_BLUR.get() && gg.xx.crystal.render.Blur.ready();
        if (blur) {
            // frosted glass: blurred world + soft tint + top sheen + hairline
            R.backdrop(0, 0, w, h, 5);
            R.roundV(0, 0, w, h, 5, R.a(0x1C1C2A, (int) (bg * 0.62f * 255)), R.a(0x0A0A12, (int) (bg * 0.8f * 255)));
            R.roundV(0.5f, 0.5f, w - 0.5f, Math.min(h, 9), 4.5f, 0x16FFFFFF, 0x00FFFFFF);
            R.ringV(0, 0, w, h, 5, 1, 0x38FFFFFF, 0x10FFFFFF);
        } else {
            R.roundV(0, 0, w, h, 4, R.a(0x161622, (int) (bg * 255)), bg());
            R.ringV(0, 0, w, h, 4, 1, 0x24FFFFFF, 0x0AFFFFFF);
        }
    }
    static void txt(String s, float x, float y, int c) { R.text(s, x, y, c, 8, false, Modules.HUD_SHADOW.get() && Modules.HUD_BG.f() < 20); }
    static void bold(String s, float x, float y, int c) { R.text(s, x, y, c, 8, true, Modules.HUD_SHADOW.get() && Modules.HUD_BG.f() < 20); }
    static float tw(String s) { return R.width(s, 8, false); }
    static float bw(String s) { return R.width(s, 8, true); }
    static final int DIM = 0xFFA6A6BC, WHITE = 0xFFF4F4FA, RED = 0xFFFF4D6A, AMBER = 0xFFFFC23F, GREEN = 0xFF4DFFA0;

    /** "LABEL value" pill. */
    static void stat(String label, String value, int vc) {
        float lw = bw(label), vw = bw(value);
        float w = PAD + 3 + lw + 5 + vw + PAD, h = LINE + 2;
        panel(w, h);
        R.pill(PAD - 1, 4.5f, PAD + 1, h - 4.5f, Modules.accent());
        txt(label, PAD + 4, 4, DIM);
        bold(value, PAD + 4 + lw + 5, 4, vc);
        HUD_SIZE[0] = w; HUD_SIZE[1] = h;
    }
    static final float[] HUD_SIZE = new float[2];

    static int ping(UUID id) {
        if (MC.getNetworkHandler() == null) return 0;
        PlayerListEntry e = MC.getNetworkHandler().getPlayerListEntry(id);
        return e == null ? 0 : e.getLatency();
    }
    static int pingColor(int p) { return p < 60 ? GREEN : p < 120 ? AMBER : RED; }
    static int count(Item i) { return MC.player == null ? 0 : MC.player.getInventory().count(i); }
    static int duraColor(float f) { return f > 0.5f ? GREEN : f > 0.25f ? AMBER : RED; }

    private static HudElement add(HudElement e) { ALL.add(e); return e; }

    static {
        add(new HudElement(Modules.H_WATERMARK, 0.006f, 0.008f) {
            public void draw(boolean edit) {
                float w = 18 + bw("XX") + 3 + tw("CRYSTAL") + PAD + 2, h = LINE + 4;
                panel(w, h);
                int a1 = Modules.accent(), a2 = Modules.accent2();
                R.blob(10, h / 2, 9, R.a(a1, 90));
                R.diamond(10, h / 2, 3.6f, 5.6f, a1);
                R.diamond(10, h / 2 - 1, 1.6f, 2.6f, R.a(0xFFFFFF, 150));
                bold("XX", 18, 5, a2);
                txt("CRYSTAL", 18 + bw("XX") + 3, 5, WHITE);
                size(w, h);
            }
        });
        add(new HudElement(Modules.H_FPS, 0.006f, 0.092f) {
            public void draw(boolean edit) { int f = MC.getCurrentFps(); stat("FPS", String.valueOf(f), f >= 120 ? WHITE : f >= 60 ? AMBER : RED); size(HUD_SIZE[0], HUD_SIZE[1]); }
        });
        add(new HudElement(Modules.H_PING, 0.006f, 0.167f) {
            public void draw(boolean edit) { int p = MC.player == null ? 0 : ping(MC.player.getUuid()); stat("PING", p + "ms", pingColor(p)); size(HUD_SIZE[0], HUD_SIZE[1]); }
        });
        add(new HudElement(Modules.H_CPS, 0.006f, 0.242f) {
            public void draw(boolean edit) { stat("CPS", Stats.left() + " | " + Stats.right(), WHITE); size(HUD_SIZE[0], HUD_SIZE[1]); }
        });
        add(new HudElement(Modules.H_CRYSTALS, 0.006f, 0.317f) {
            public void draw(boolean edit) {
                String v = Stats.places() + "/s";
                String b = "  " + Stats.breaks() + " hit/s";
                float w0 = PAD + 13 + bw(v) + tw(b) + PAD, h = LINE + 2;
                panel(w0, h);
                R.diamond(PAD + 4, h / 2, 2.6f, 4.2f, Modules.accent());
                bold(v, PAD + 12, 4, WHITE);
                txt(b, PAD + 12 + bw(v), 4, DIM);
                size(w0, h);
            }
        });
        add(new HudElement(Modules.H_POPLIST, 0.006f, 0.395f) {
            public void draw(boolean edit) {
                List<Map.Entry<UUID, Pops.Entry>> rows = new ArrayList<>(Pops.MAP.entrySet());
                rows.removeIf(e -> e.getValue().pops <= 0);
                rows.sort(Comparator.comparingLong((Map.Entry<UUID, Pops.Entry> e) -> e.getValue().last).reversed());
                if (rows.size() > 6) rows = rows.subList(0, 6);
                List<String[]> show = new ArrayList<>();
                for (var e : rows) show.add(new String[] { e.getValue().name, String.valueOf(e.getValue().pops), String.valueOf(e.getValue().last) });
                if (show.isEmpty()) {
                    if (!edit) { size(60, 16); return; }
                    show.add(new String[] { "Opponent", "3", "0" });
                    show.add(new String[] { "Steve", "1", "0" });
                }
                float w = bw("POPS") + PAD * 2;
                for (String[] r : show) w = Math.max(w, PAD + tw(r[0]) + 10 + bw(r[1]) + PAD);
                float h = PAD + LINE + show.size() * LINE + 2;
                panel(w, h);
                bold("POPS", PAD, PAD, Modules.accent());
                float y = PAD + LINE;
                long now = System.currentTimeMillis();
                for (String[] r : show) {
                    float flash = Math.max(0, 1 - (now - Long.parseLong(r[2])) / 900f);
                    if (flash > 0) R.round(2, y - 2, w - 2, y + LINE - 3, 3, R.a(Modules.accent(), (int) (70 * flash)));
                    txt(r[0], PAD, y, WHITE);
                    String n = r[1];
                    bold(n, w - PAD - bw(n), y, R.mix(AMBER, RED, Math.min(1, Integer.parseInt(n) / 6f)));
                    y += LINE;
                }
                size(w, h);
            }
        });
        add(new HudElement(Modules.H_KEYS, 0.006f, 0.93f) {
            public void draw(boolean edit) {
                float k = 16, g = 2, w = k * 3 + g * 2;
                var o = MC.options;
                key("W", k + g, 0, k, k, o.forwardKey.isPressed());
                key("A", 0, k + g, k, k, o.leftKey.isPressed());
                key("S", k + g, k + g, k, k, o.backKey.isPressed());
                key("D", (k + g) * 2, k + g, k, k, o.rightKey.isPressed());
                float hw = (w - g) / 2, y = (k + g) * 2;
                key("LMB " + Stats.left(), 0, y, hw, k, Stats.leftDown);
                key("RMB " + Stats.right(), hw + g, y, hw, k, Stats.rightDown);
                key("", 0, y + k + g, w, 8, o.jumpKey.isPressed());
                size(w, y + k + g + 8);
            }
            void key(String s, float x, float y, float w, float h, boolean down) {
                R.round(x, y, x + w, y + h, 3, down ? R.a(Modules.accent(), 200) : bg());
                R.ring(x, y, x + w, y + h, 3, 1, down ? R.a(0xFFFFFF, 90) : 0x1EFFFFFF);
                if (s.isEmpty()) R.rect(x + w / 2 - 8, y + h / 2 - 0.5f, x + w / 2 + 8, y + h / 2 + 0.5f, down ? 0xFF000000 : DIM);
                else R.center(s, x + w / 2, y + (h - 7) / 2f, down ? 0xFF0A0A0F : WHITE, s.length() > 1 ? 6.5f : 8, true);
            }
        });
        add(new HudElement(Modules.H_COORDS, 0.006f, 0.99f) {
            public void draw(boolean edit) {
                if (MC.player == null) { size(40, 15); return; }
                var p = MC.player;
                String xyz = String.format("%d  %d  %d", p.getBlockX(), p.getBlockY(), p.getBlockZ());
                String f = p.getHorizontalFacing().asString().substring(0, 1).toUpperCase();
                float w = PAD + bw("XYZ") + 5 + tw(xyz) + 6 + bw(f) + PAD, h = LINE + 2;
                panel(w, h);
                bold("XYZ", PAD, 4, Modules.accent());
                txt(xyz, PAD + bw("XYZ") + 5, 4, WHITE);
                bold(f, w - PAD - bw(f), 4, DIM);
                size(w, h);
            }
        });
        add(new HudElement(Modules.H_EFFECTS, 0.995f, 0.008f) {
            public void draw(boolean edit) {
                List<String[]> rows = new ArrayList<>();
                if (MC.player != null) for (StatusEffectInstance e : MC.player.getStatusEffects()) {
                    String name = e.getEffectType().value().getName().getString() + (e.getAmplifier() > 0 ? " " + (e.getAmplifier() + 1) : "");
                    String t = e.isInfinite() ? "∞" : String.format("%d:%02d", e.getDuration() / 1200, (e.getDuration() / 20) % 60);
                    rows.add(new String[] { name, t, e.getDuration() < 200 && !e.isInfinite() ? "1" : "0", String.valueOf(e.getEffectType().value().getColor()) });
                }
                if (rows.isEmpty()) {
                    if (!edit) { size(70, 16); return; }
                    rows.add(new String[] { "Strength 2", "2:41", "0", "16762624" });
                    rows.add(new String[] { "Fire Resistance", "0:08", "1", "16750848" });
                }
                float w = 0;
                for (String[] r : rows) w = Math.max(w, PAD + 8 + tw(r[0]) + 10 + bw(r[1]) + PAD);
                float h = PAD + rows.size() * LINE - 1;
                panel(w, h);
                float y = PAD - 1;
                boolean blink = (System.currentTimeMillis() / 300) % 2 == 0;
                for (String[] r : rows) {
                    R.circle(PAD + 2.5f, y + 4, 2.5f, 0xFF000000 | Integer.parseInt(r[3]));
                    txt(r[0], PAD + 8, y, WHITE);
                    bold(r[1], w - PAD - bw(r[1]), y, r[2].equals("1") ? (blink ? RED : AMBER) : DIM);
                    y += LINE;
                }
                size(w, h);
            }
        });
        add(new HudElement(Modules.H_ARMOR, 0.995f, 0.155f) {
            public void draw(boolean edit) {
                boolean col = Modules.ARMOR_LAYOUT.is("column");
                EquipmentSlot[] slots = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };
                float cw = 30, ch = 26;
                float w = col ? cw + 4 : cw * 4 + 4, h = col ? ch * 4 + 4 : ch + 4;
                panel(w, h);
                for (int i = 0; i < 4; i++) {
                    ItemStack s = MC.player == null ? ItemStack.EMPTY : MC.player.getEquippedStack(slots[i]);
                    if (s.isEmpty() && edit) s = new ItemStack(new Item[] { Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS }[i]);
                    float x = 2 + (col ? 0 : i * cw), y = 2 + (col ? i * ch : 0);
                    if (s.isEmpty()) { R.round(x + 8, y + 3, x + 22, y + 17, 3, 0x14FFFFFF); continue; }
                    R.item(s, x + 7, y + 1, 16);
                    if (s.isDamageable()) {
                        float f = 1 - s.getDamage() / (float) s.getMaxDamage();
                        String pc = Math.round(f * 100) + "%";
                        R.center(pc, x + cw / 2, y + 17.5f, duraColor(f), 6.5f, true);
                    }
                }
                size(w, h);
            }
        });
        add(new HudElement(Modules.H_ITEMS, 0.995f, 0.91f) {
            public void draw(boolean edit) {
                List<Item> items = new ArrayList<>();
                if (Modules.ITEMS_TOTEM.get()) items.add(Items.TOTEM_OF_UNDYING);
                if (Modules.ITEMS_CRYSTAL.get()) items.add(Items.END_CRYSTAL);
                if (Modules.ITEMS_OBBY.get()) items.add(Items.OBSIDIAN);
                if (Modules.ITEMS_ANCHOR.get()) items.add(Items.RESPAWN_ANCHOR);
                if (Modules.ITEMS_GLOW.get()) items.add(Items.GLOWSTONE);
                if (Modules.ITEMS_GAPPLE.get()) items.add(Items.GOLDEN_APPLE);
                if (Modules.ITEMS_PEARL.get()) items.add(Items.ENDER_PEARL);
                if (Modules.ITEMS_XP.get()) items.add(Items.EXPERIENCE_BOTTLE);
                boolean col = Modules.ITEMS_LAYOUT.is("column");
                float cw = col ? 42 : 24, ch = col ? 18 : 28;
                int n = Math.max(1, items.size());
                float w = col ? cw + 4 : cw * n + 4, h = col ? ch * n + 4 : ch + 4;
                panel(w, h);
                for (int i = 0; i < items.size(); i++) {
                    Item it = items.get(i);
                    int c = count(it);
                    float x = 2 + (col ? 0 : i * cw), y = 2 + (col ? i * ch : 0);
                    int tc = c == 0 ? RED : (it == Items.TOTEM_OF_UNDYING && c <= 2) ? AMBER : WHITE;
                    if (c == 0) R.round(x + 1, y + 1, x + cw - 1, y + ch - 1, 3, R.a(RED, 34));
                    if (col) {
                        R.item(new ItemStack(it), x + 3, y + 1, 16);
                        R.right(String.valueOf(c), x + cw - 4, y + 5, tc, 8, true);
                    } else {
                        R.item(new ItemStack(it), x + 4, y + 1, 16);
                        R.center(String.valueOf(c), x + cw / 2, y + 18.5f, tc, 7, true);
                    }
                }
                size(w, h);
            }
        });
        add(new HudElement(Modules.H_TARGET, 0.5f, 0.8f) {
            public void draw(boolean edit) {
                PlayerEntity t = Target.get();
                if (t == null && edit) t = MC.player;
                if (t == null) { size(150, 44); return; }
                float w = 150, h = 44;
                panel(w, h);
                if (t instanceof AbstractClientPlayerEntity ap) PlayerSkinDrawer.draw(R.ctx, ap.getSkinTextures(), (int) PAD, (int) PAD, 26);
                float x = PAD + 31;
                bold(R.clip(t.getName().getString(), w - x - 40, 8, true), x, PAD, WHITE);
                int pops = Pops.of(t.getUuid());
                String ps = pops + " pop" + (pops == 1 ? "" : "s");
                R.pill(w - PAD - bw(ps) - 8, PAD - 1.5f, w - PAD, PAD + 9.5f, pops > 0 ? R.a(Modules.accent(), 70) : 0x16FFFFFF);
                R.text(ps, w - PAD - bw(ps) - 4, PAD, pops > 0 ? WHITE : DIM, 8, true);
                float hp = t.getHealth(), ab = t.getAbsorptionAmount(), max = t.getMaxHealth();
                float bx1 = x, bx2 = w - PAD, by = PAD + 13;
                R.pill(bx1, by, bx2, by + 5, 0x22FFFFFF);
                float f = Math.max(0, Math.min(1, hp / max));
                int hc = R.mix(RED, GREEN, f);
                if (f > 0) R.pill(bx1, by, bx1 + (bx2 - bx1) * f, by + 5, hc);
                if (ab > 0) R.pill(bx1, by, bx1 + (bx2 - bx1) * Math.min(1, ab / max), by + 2, AMBER);
                String hs = String.format("%.1f", hp + ab) + " hp";
                String ds = MC.player == null ? "" : String.format("%.1fm", MC.player.distanceTo(t));
                int pg = ping(t.getUuid());
                R.text(hs, x, by + 8, hc, 7, true);
                R.text(ds, x + R.width(hs, 7, true) + 8, by + 8, DIM, 7, false);
                R.right(pg + "ms", w - PAD, by + 8, pingColor(pg), 7, false);
                // armor durability strip
                EquipmentSlot[] slots = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };
                float sx = PAD, sy = h - 6, sw = 26f / 4;
                for (int i = 0; i < 4; i++) {
                    ItemStack s = t.getEquippedStack(slots[i]);
                    int c = 0x22FFFFFF;
                    if (!s.isEmpty()) c = s.isDamageable() ? duraColor(1 - s.getDamage() / (float) s.getMaxDamage()) : WHITE;
                    R.pill(sx + i * sw + 0.5f, sy, sx + (i + 1) * sw - 0.5f, sy + 2.5f, c);
                }
                size(w, h);
            }
        });
        add(new HudElement(Modules.H_TOTEMWARN, 0.5f, 0.38f) {
            public void draw(boolean edit) {
                int left = count(Items.TOTEM_OF_UNDYING);
                boolean held = MC.player != null && (MC.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING) || MC.player.getMainHandStack().isOf(Items.TOTEM_OF_UNDYING));
                String s; int c;
                if (MC.player == null) { size(80, 16); return; }
                if (!held && left == 0) { s = "NO TOTEMS"; c = RED; }
                else if (!held) { s = "NO TOTEM IN HAND"; c = RED; }
                else if (left <= Modules.TOTEMWARN_AT.f()) { s = left == 1 ? "LAST TOTEM" : left + " TOTEMS LEFT"; c = AMBER; }
                else if (edit) { s = "LAST TOTEM"; c = AMBER; }
                else { size(bw("LAST TOTEM") + 30, 18); return; }
                float pulse = 0.65f + 0.35f * (float) Math.sin(System.currentTimeMillis() / 140.0);
                float w = bw(s) + 30, h = 18;
                R.glow(0, 0, w, h, 6, 8, R.a(c, (int) (90 * pulse)));
                R.round(0, 0, w, h, 6, R.a(0x120A0E, 200));
                R.ring(0, 0, w, h, 6, 1, R.a(c, (int) (220 * pulse)));
                R.item(new ItemStack(Items.TOTEM_OF_UNDYING), 4, 1, 16);
                R.text(s, 24, 5, R.a(c, (int) (255 * (0.75f + 0.25f * pulse))), 8, true);
                size(w, h);
            }
        });
        add(new HudElement(Modules.H_COOLDOWNS, 0.5f, 0.62f) {
            public void draw(boolean edit) {
                Item[] its = { Items.ENDER_PEARL, Items.WIND_CHARGE, Items.CHORUS_FRUIT, Items.SHIELD };
                List<Object[]> rows = new ArrayList<>();
                if (MC.player != null) for (Item it : its) {
                    float f = MC.player.getItemCooldownManager().getCooldownProgress(new ItemStack(it), 0);
                    if (f > 0) rows.add(new Object[] { it, f });
                }
                if (rows.isEmpty() && edit) { rows.add(new Object[] { Items.ENDER_PEARL, 0.6f }); rows.add(new Object[] { Items.SHIELD, 0.3f }); }
                if (rows.isEmpty()) { size(60, 14); return; }
                float cw = 30, w = rows.size() * cw + 2, h = 22;
                panel(w, h);
                for (int i = 0; i < rows.size(); i++) {
                    float x = 1 + i * cw;
                    float f = (Float) rows.get(i)[1];
                    R.item(new ItemStack((Item) rows.get(i)[0]), x + 2, 3, 14);
                    R.pill(x + 18, 5, x + 21, 17, 0x26FFFFFF);
                    R.pill(x + 18, 5 + 12 * (1 - f), x + 21, 17, R.mix(GREEN, RED, f));
                }
                size(w, h);
            }
        });
        add(new HudElement(Modules.H_ARMORWARN, 0.5f, 0.29f) {
            public void draw(boolean edit) {
                String warn = null; ItemStack piece = ItemStack.EMPTY;
                if (MC.player != null) for (EquipmentSlot sl : new EquipmentSlot[] { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET }) {
                    ItemStack s = MC.player.getEquippedStack(sl);
                    if (s.isEmpty() || !s.isDamageable()) continue;
                    float f = 1 - s.getDamage() / (float) s.getMaxDamage();
                    if (f * 100 <= Modules.ARMORWARN_AT.f()) { warn = Math.round(f * 100) + "% " + sl.getName().toUpperCase(); piece = s; break; }
                }
                if (warn == null && edit) { warn = "9% CHEST"; piece = new ItemStack(Items.NETHERITE_CHESTPLATE); }
                if (warn == null) { size(90, 18); return; }
                float pulse = 0.6f + 0.4f * (float) Math.sin(System.currentTimeMillis() / 120.0);
                float w = bw(warn) + 30, h = 18;
                R.glow(0, 0, w, h, 6, 7, R.a(RED, (int) (80 * pulse)));
                R.round(0, 0, w, h, 6, R.a(0x120A0E, 200));
                R.ring(0, 0, w, h, 6, 1, R.a(RED, (int) (220 * pulse)));
                R.item(piece, 4, 1, 16);
                R.text(warn, 24, 5, R.a(RED, 255), 8, true);
                size(w, h);
            }
        });
        add(new HudElement(Modules.H_CLOCK, 0.995f, 0.99f) {
            public void draw(boolean edit) { LocalTime t = LocalTime.now(); stat("TIME", String.format("%02d:%02d", t.getHour(), t.getMinute()), WHITE); size(HUD_SIZE[0], HUD_SIZE[1]); }
        });
        add(new HudElement(Modules.H_SPEED, 0.006f, 0.86f) {
            public void draw(boolean edit) {
                double v = 0;
                if (MC.player != null) { var d = MC.player.getVelocity(); v = Math.sqrt(d.x * d.x + d.z * d.z) * 20; }
                stat("SPEED", String.format("%.1f b/s", v), WHITE); size(HUD_SIZE[0], HUD_SIZE[1]);
            }
        });
    }

    /** In-game HUD pass (after vanilla HUD). */
    public static void render(DrawContext ctx) {
        if (MC.options.hudHidden || MC.player == null) return;
        if (MC.currentScreen instanceof HudEditor) return;
        R.bind(ctx);
        drawAll(ctx, false);
    }

    static void drawAll(DrawContext ctx, boolean edit) {
        float sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        for (HudElement e : ALL) {
            if (!e.module.on()) continue;
            R.push();
            R.translate(Math.round(e.x(sw) * 2) / 2f, Math.round(e.y(sh) * 2) / 2f);
            R.scale(e.scale);
            e.draw(edit);
            R.pop();
        }
    }

    private Hud() {}
}
