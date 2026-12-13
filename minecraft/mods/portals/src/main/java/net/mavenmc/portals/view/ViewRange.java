package net.mavenmc.portals.view;

/**
 * Portal view: the game only holds the world around the player, as far as the render distance reaches. The view shows
 * the other end only while it lies inside that area with some land around it; otherwise the portal stays normal instead
 * of showing a half picture (owner decision 2026-12-13, option A).
 */
public final class ViewRange {
    /** Chunks of land the other end needs around it inside the player's loaded area. */
    public static final int MARGIN_CHUNKS = 2;

    private ViewRange() {
    }

    /** Whether a portal at block (x, z) is close enough to a player at block (playerX, playerZ). */
    public static boolean reachable(double playerX, double playerZ, double x, double z, int renderDistance) {
        int dx = Math.abs(chunk(x) - chunk(playerX));
        int dz = Math.abs(chunk(z) - chunk(playerZ));
        return Math.max(dx, dz) <= renderDistance - MARGIN_CHUNKS;
    }

    private static int chunk(double block) {
        return (int) Math.floor(block) >> 4;
    }
}
