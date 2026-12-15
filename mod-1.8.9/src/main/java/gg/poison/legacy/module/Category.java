package gg.poison.legacy.module;

public enum Category {
    RENDER("Render"), COSMETIC("Cosmetics"), WORLD("World"), FX("Effects"), ANIM("Animations"), CAMERA("Camera"), HUD("HUD"), MUSIC("Music"), CRYPTO("Crypto"), UTIL("Utility"), PERF("Performance");

    public final String title;
    Category(String title) { this.title = title; }
}
