package gg.xx.crystal.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.GraphicsMode;
import net.minecraft.particle.ParticlesMode;
import net.minecraft.client.option.SimpleOption;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Vanilla video options shown on the Performance page, plus the one-click CPvP preset. */
public final class GameOpts {
    public static abstract class Opt {
        public final String label, group;
        Opt(String group, String label) { this.group = group; this.label = label; }
        public abstract String display();
    }
    public static final class Num extends Opt {
        final Function<GameOptions, SimpleOption<?>> get; public final double min, max, step; final boolean isInt; final String unit;
        Num(String g, String l, Function<GameOptions, SimpleOption<?>> get, double min, double max, double step, boolean isInt, String unit) {
            super(g, l); this.get = get; this.min = min; this.max = max; this.step = step; this.isInt = isInt; this.unit = unit;
        }
        @SuppressWarnings("unchecked")
        public double value() { Object v = get.apply(o()).getValue(); return ((Number) v).doubleValue(); }
        @SuppressWarnings({ "unchecked", "rawtypes" })
        public void set(double v) {
            v = Math.max(min, Math.min(max, Math.round((v - min) / step) * step + min));
            SimpleOption opt = get.apply(o());
            Object nv = isInt ? (Object) (int) Math.round(v) : (Object) v;
            if (!nv.equals(opt.getValue())) { opt.setValue(nv); dirty = true; }
        }
        public String display() {
            double v = value();
            if (label.equals("Max FPS") && v >= 260) return "Unlimited";
            if (unit.equals("%")) return Math.round(v * 100) + "%";
            return (isInt ? String.valueOf((int) Math.round(v)) : String.format("%.2f", v)) + unit;
        }
    }
    public static final class Choice<T> extends Opt {
        final Function<GameOptions, SimpleOption<T>> get; final T[] values; final String[] names;
        Choice(String g, String l, Function<GameOptions, SimpleOption<T>> get, T[] values, String... names) { super(g, l); this.get = get; this.values = values; this.names = names; }
        public void cycle(int dir) {
            SimpleOption<T> opt = get.apply(o());
            int i = 0;
            for (int k = 0; k < values.length; k++) if (values[k].equals(opt.getValue())) i = k;
            opt.setValue(values[Math.floorMod(i + dir, values.length)]);
            dirty = true;
        }
        public String display() {
            Object v = get.apply(o()).getValue();
            for (int k = 0; k < values.length; k++) if (values[k].equals(v)) return names[k];
            return String.valueOf(v);
        }
        public boolean isOn() { return Boolean.TRUE.equals(get.apply(o()).getValue()); }
        public boolean isBool() { return values instanceof Boolean[]; }
    }

    static boolean dirty;
    static GameOptions o() { return MinecraftClient.getInstance().options; }
    private static final Boolean[] BOOL = { false, true };

    public static final List<Opt> ALL = new ArrayList<>();
    static {
        ALL.add(new Num("Rendering", "Render distance", GameOptions::getViewDistance, 2, 32, 1, true, " chunks"));
        ALL.add(new Num("Rendering", "Simulation distance", GameOptions::getSimulationDistance, 5, 32, 1, true, " chunks"));
        ALL.add(new Num("Rendering", "Max FPS", GameOptions::getMaxFps, 10, 260, 10, true, ""));
        ALL.add(new Choice<>("Rendering", "VSync", GameOptions::getEnableVsync, BOOL, "Off", "On"));
        ALL.add(new Choice<>("Rendering", "Graphics", GameOptions::getGraphicsMode, new GraphicsMode[] { GraphicsMode.FAST, GraphicsMode.FANCY }, "Fast", "Fancy"));
        ALL.add(new Num("Rendering", "Entity distance", GameOptions::getEntityDistanceScaling, 0.5, 5, 0.25, false, "x"));
        ALL.add(new Choice<>("Visual", "Clouds", GameOptions::getCloudRenderMode, new CloudRenderMode[] { CloudRenderMode.OFF, CloudRenderMode.FAST, CloudRenderMode.FANCY }, "Off", "Fast", "Fancy"));
        ALL.add(new Choice<>("Visual", "Particles", GameOptions::getParticles, new ParticlesMode[] { ParticlesMode.MINIMAL, ParticlesMode.DECREASED, ParticlesMode.ALL }, "Minimal", "Decreased", "All"));
        ALL.add(new Choice<>("Visual", "Entity shadows", GameOptions::getEntityShadows, BOOL, "Off", "On"));
        ALL.add(new Choice<>("Visual", "Smooth lighting", GameOptions::getAo, BOOL, "Off", "On"));
        ALL.add(new Num("Visual", "Biome blend", GameOptions::getBiomeBlendRadius, 0, 7, 1, true, ""));
        ALL.add(new Num("Camera", "FOV", GameOptions::getFov, 30, 110, 1, true, ""));
        ALL.add(new Num("Camera", "FOV effects", GameOptions::getFovEffectScale, 0, 1, 0.05, false, "%"));
        ALL.add(new Num("Camera", "Distortion effects", GameOptions::getDistortionEffectScale, 0, 1, 0.05, false, "%"));
        ALL.add(new Choice<>("Camera", "View bobbing", GameOptions::getBobView, BOOL, "Off", "On"));
        ALL.add(new Num("Camera", "Menu blur", GameOptions::getMenuBackgroundBlurriness, 0, 10, 1, true, ""));
    }

    /** Competitive defaults most crystal players run. */
    @SuppressWarnings("unchecked")
    public static void cpvpPreset() {
        GameOptions g = o();
        g.getViewDistance().setValue(8);
        g.getSimulationDistance().setValue(6);
        g.getMaxFps().setValue(260);
        g.getEnableVsync().setValue(false);
        g.getGraphicsMode().setValue(GraphicsMode.FAST);
        g.getCloudRenderMode().setValue(CloudRenderMode.OFF);
        g.getParticles().setValue(ParticlesMode.DECREASED);
        g.getEntityShadows().setValue(false);
        g.getBiomeBlendRadius().setValue(0);
        g.getFovEffectScale().setValue(0.0);
        g.getDistortionEffectScale().setValue(0.0);
        g.getEntityDistanceScaling().setValue(1.0);
        dirty = true;
        save();
    }

    public static void save() {
        if (!dirty) return;
        dirty = false;
        o().write();
    }

    private GameOpts() {}
}
