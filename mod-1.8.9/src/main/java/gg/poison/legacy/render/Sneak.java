package gg.poison.legacy.render;

import gg.poison.legacy.module.Modules;

/** Smooth sneak camera: eases the eye height instead of snapping (camera only, never hit detection). */
public final class Sneak {
    private static float cur = Float.NaN;
    private static long last;

    public static float eye(float target) {
        if (!Modules.SMOOTH_SNEAK.on()) { cur = target; return target; }
        long now = System.nanoTime();
        float dt = last == 0 ? 0 : Math.min(0.1f, (now - last) / 1e9f);
        last = now;
        if (Float.isNaN(cur) || Math.abs(target - cur) > 0.5f) cur = target;
        float k = 1f - (float) Math.exp(-dt * 14f * Modules.SNEAK_SPEED.f());
        cur += (target - cur) * k;
        return cur;
    }

    private Sneak() {}
}
