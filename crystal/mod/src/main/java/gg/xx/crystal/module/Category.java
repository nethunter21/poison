package gg.xx.crystal.module;

public enum Category {
    CRYSTAL("Crystal", "crystal"), VISUALS("Visuals", "eye"), HUD("HUD", "hud"), PERFORMANCE("Performance", "bolt"), CLIENT("Client", "gear");
    public final String label, icon;
    Category(String l, String i) { label = l; icon = i; }
}
