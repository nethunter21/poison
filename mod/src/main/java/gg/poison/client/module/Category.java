package gg.poison.client.module;

public enum Category {
    RENDER("Render", "◈"), COSMETIC("Cosmetics", "✿"), FX("Effects", "✺"), ANIM("Animations", "✦"), CAMERA("Camera", "◉"), HUD("HUD", "▦"),
    WORLD("World", "☁"), MUSIC("Music", "♫"), CRYPTO("Crypto", "₿"), UTIL("Utility", "⚙"), PERF("Performance", "⚡");

    public final String title, icon;
    Category(String title, String icon) { this.title = title; this.icon = icon; }
}
