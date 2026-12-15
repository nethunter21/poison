package gg.xx.crystal.hud;

import gg.xx.crystal.module.Module;

/** A draggable, scalable HUD element. Position is stored as a fraction of the free screen space so it survives resizes. */
public abstract class HudElement {
    public final String id;
    public final Module module;
    public float fx, fy, scale = 1;
    public final float dfx, dfy;
    /** Size measured on the last frame (unscaled). */
    public float w = 40, h = 12;

    protected HudElement(Module module, float fx, float fy) {
        this.id = module.id; this.module = module; this.fx = this.dfx = fx; this.fy = this.dfy = fy;
    }

    /** Draw at (0,0); edit = HUD editor preview (show sample data when there is none). Must call size(). */
    public abstract void draw(boolean edit);
    protected void size(float w, float h) { this.w = Math.max(4, w); this.h = Math.max(4, h); }

    public float x(float sw) { return fx * Math.max(0, sw - w * scale); }
    /** fy < 0.5: top edge at fy*sh (grows down). fy >= 0.5: bottom edge at fy*sh (grows up). */
    public float y(float sh) {
        float hh = h * scale;
        float y = fy < 0.5f ? fy * sh : fy * sh - hh;
        return Math.max(0, Math.min(sh - hh, y));
    }
    public void setY(float y, float sh) {
        float hh = h * scale;
        fy = (y + hh / 2 < sh / 2) ? y / sh : (y + hh) / sh;
        fy = Math.max(0, Math.min(1, fy));
    }
    public void reset() { fx = dfx; fy = dfy; scale = 1; }
}
