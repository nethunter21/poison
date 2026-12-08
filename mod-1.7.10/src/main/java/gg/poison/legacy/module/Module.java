package gg.poison.legacy.module;

import java.util.ArrayList;
import java.util.List;

public class Module {
    public final String id, name, description;
    public final Category category;
    public final List<Setting<?>> settings = new ArrayList<Setting<?>>();
    private boolean enabled;
    /** 0..1 slide animation for the array list. */
    public float anim;
    /** LWJGL key code bound with middle-click in the menu, or -1. */
    public int key = -1;

    public Module(String id, String name, Category category, boolean on, String description) {
        this.id = id; this.name = name; this.category = category; this.enabled = on; this.description = description;
        this.anim = on ? 1 : 0;
    }

    public Module bind(int k) { key = k; return this; }
    public <S extends Setting<?>> S add(S s) { settings.add(s); return s; }
    public boolean on() { return enabled; }
    public void setEnabled(boolean v) { enabled = v; }
    public void toggle() { enabled = !enabled; }
}
