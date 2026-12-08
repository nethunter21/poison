package gg.poison.legacy.render;

import org.lwjgl.opengl.GL11;

/**
 * Batched camera-facing sprites for world effects: soft glow halos and anti-aliased cores
 * from the shared generated textures. One bind + one glBegin per texture per frame.
 */
public final class Sprites {
    static double rx, ry, rz, ux, uy, uz;
    private static boolean open;

    /** Camera basis from yaw / pitch (degrees). */
    public static void basis(float yawDeg, float pitchDeg) {
        double yaw = Math.toRadians(yawDeg), pitch = Math.toRadians(pitchDeg);
        rx = Math.cos(yaw); ry = 0; rz = Math.sin(yaw);
        ux = Math.sin(yaw) * Math.sin(pitch); uy = Math.cos(pitch); uz = -Math.cos(yaw) * Math.sin(pitch);
    }

    /** Start a batch with the glow (soft) or disc (crisp) texture, additive or normal blending. */
    public static void begin(boolean soft, boolean additive) {
        Gl.begin();
        Gl.additive(additive);
        Gl.depth(true, false);
        Gl.bind(soft ? Gfx.glowTexture() : Gfx.disc());
        GL11.glBegin(GL11.GL_QUADS);
        open = true;
    }

    public static void end() {
        if (!open) return;
        GL11.glEnd();
        open = false;
        Gl.depth(true, true);
        Gl.end();
    }

    /** Billboard of half-size s at camera-relative position. */
    public static void quad(double x, double y, double z, double s, int col) {
        Gfx.color(col);
        double ax = (rx + ux) * s, ay = (ry + uy) * s, az = (rz + uz) * s;
        double bx = (rx - ux) * s, by = (ry - uy) * s, bz = (rz - uz) * s;
        GL11.glTexCoord2f(0, 0); GL11.glVertex3d(x - ax, y - ay, z - az);
        GL11.glTexCoord2f(0, 1); GL11.glVertex3d(x - bx, y - by, z - bz);
        GL11.glTexCoord2f(1, 1); GL11.glVertex3d(x + ax, y + ay, z + az);
        GL11.glTexCoord2f(1, 0); GL11.glVertex3d(x + bx, y + by, z + bz);
    }

    /** Sprite stretched along a direction (streaks, shards): half-length vector (dx,dy,dz), half-width w. */
    public static void stretched(double x, double y, double z, double dx, double dy, double dz, double w, int col) {
        // width axis = direction x view direction, so the sprite always faces the camera
        double fx = ry * uz - rz * uy, fy = rz * ux - rx * uz, fz = rx * uy - ry * ux;
        double cx = dy * fz - dz * fy, cy = dz * fx - dx * fz, cz = dx * fy - dy * fx;
        double len = Math.sqrt(cx * cx + cy * cy + cz * cz);
        if (len < 1e-6) { cx = ux; cy = uy; cz = uz; len = 1; }
        cx = cx / len * w; cy = cy / len * w; cz = cz / len * w;
        Gfx.color(col);
        GL11.glTexCoord2f(0, 0.5f); GL11.glVertex3d(x - dx, y - dy, z - dz);
        GL11.glTexCoord2f(0.5f, 0); GL11.glVertex3d(x + cx, y + cy, z + cz);
        GL11.glTexCoord2f(1, 0.5f); GL11.glVertex3d(x + dx, y + dy, z + dz);
        GL11.glTexCoord2f(0.5f, 1); GL11.glVertex3d(x - cx, y - cy, z - cz);
    }

    private Sprites() {}
}
