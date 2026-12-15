package gg.poison.legacy.gui;

/** Drawing + platform services the shared menu needs. One small implementation per Minecraft version. */
public abstract class Ui {
    public abstract void rect(float x1, float y1, float x2, float y2, int c);
    public abstract void grad(float x1, float y1, float x2, float y2, int tl, int tr, int br, int bl);
    public abstract void round(float x1, float y1, float x2, float y2, float r, int c);
    public abstract void glow(float x1, float y1, float x2, float y2, float r, float size, int c);
    public abstract void blob(float cx, float cy, float r, int c);
    public abstract void text(String s, float x, float y, int c, float size, boolean bold);
    public abstract float width(String s, float size, boolean bold);
    /** Upload ARGB pixels once; returns a handle for image(). */
    public abstract int texture(int[] argb, int w, int h);
    public abstract void image(int handle, float x, float y, float w, float h, int tint);
    public abstract void scissor(float x1, float y1, float x2, float y2);
    public abstract void noScissor();
    /** Draws your own player (with cosmetics) centred at x, feet at y. */
    public abstract void player(float x, float y, float height, float yaw, float pitch);
    public abstract String keyName(int key);
    public abstract void sound();
    public abstract void save();
    public abstract void close();
    public abstract String version();

    public void hgrad(float x1, float y1, float x2, float y2, int l, int r) { grad(x1, y1, x2, y2, l, r, r, l); }
    public void vgrad(float x1, float y1, float x2, float y2, int t, int b) { grad(x1, y1, x2, y2, t, t, b, b); }
    public void pill(float x1, float y1, float x2, float y2, int c) { round(x1, y1, x2, y2, (y2 - y1) / 2f, c); }
    public void outline(float x1, float y1, float x2, float y2, float r, float w, int c) {
        // rounded outline = rounded rect minus a slightly smaller rounded rect is not possible without stencil,
        // so draw 4 thin edges + the corner glow gives the same look at these sizes
        rect(x1 + r, y1, x2 - r, y1 + w, c); rect(x1 + r, y2 - w, x2 - r, y2, c);
        rect(x1, y1 + r, x1 + w, y2 - r, c); rect(x2 - w, y1 + r, x2, y2 - r, c);
    }
    public void center(String s, float cx, float y, int c, float size, boolean bold) { text(s, cx - width(s, size, bold) / 2f, y, c, size, bold); }
    public String clip(String s, float max, float size, boolean bold) {
        if (width(s, size, bold) <= max) return s;
        while (s.length() > 1 && width(s + "…", size, bold) > max) s = s.substring(0, s.length() - 1);
        return s + "…";
    }
}
