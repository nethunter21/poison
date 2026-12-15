package gg.xx.crystal.module;

import java.util.ArrayList;
import java.util.List;

public class Module {
    public final String id, name, description;
    public final Category category;
    public final List<Setting<?>> settings = new ArrayList<>();
    private boolean enabled;
    /** GLFW key that toggles this module (-1 = none). */
    public int key = -1;
    /** 0..1 menu animation. */
    public float anim;

    public Module(String id, String name, Category category, boolean on, String description) {
        this.id = id; this.name = name; this.category = category; this.enabled = on; this.description = description; this.anim = on ? 1 : 0;
    }

    public <S extends Setting<?>> S add(S s) { settings.add(s); return s; }
    public boolean on() { return enabled; }
    public void setEnabled(boolean v) { enabled = v; }
    public void toggle() { enabled = !enabled; }
}
