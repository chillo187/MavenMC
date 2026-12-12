package net.mavenmc.portals.design;

/**
 * Forms the designer can build (TP8f): which cells of a width × height area are portal surface. The same masks are used
 * for the preview (client) and for building (server). Cells are addressed with u to the right and v upwards.
 */
public enum PortalForm {
    RECTANGLE,
    ARCH,
    CIRCLE,
    /** Owner request 2026-12-12: classic heart curve, tip at the bottom middle (where the control block is). */
    HEART;

    public static final int MIN_SIZE = 1;
    public static final int MAX_SIZE = 21;

    /** Portal cells of this form, {@code [u][v]}. */
    public boolean[][] mask(int width, int height) {
        boolean[][] mask = new boolean[width][height];
        double rx = width / 2.0;
        for (int u = 0; u < width; u++) {
            for (int v = 0; v < height; v++) {
                double cu = u + 0.5 - rx;
                mask[u][v] = switch (this) {
                    case RECTANGLE -> true;
                    case ARCH -> {
                        // Straight sides up to the arch, a half ellipse on top (as high as half the width at most).
                        double ry = Math.min(rx, height / 2.0);
                        double base = height - ry;
                        double cv = v + 0.5 - base;
                        yield cv <= 0 || (cu * cu) / (rx * rx) + (cv * cv) / (ry * ry) <= 1.0001;
                    }
                    case CIRCLE -> {
                        double ry = height / 2.0;
                        double cv = v + 0.5 - ry;
                        yield (cu * cu) / (rx * rx) + (cv * cv) / (ry * ry) <= 1.0001;
                    }
                    case HEART -> {
                        double hx = (cu / rx) * 1.2;
                        double hy = (v + 0.5) / height * 2.35 - 1.1;
                        double a = hx * hx + hy * hy - 1;
                        yield a * a * a - hx * hx * hy * hy * hy <= 0;
                    }
                };
            }
        }
        if (this == HEART) {
            // The tip always sits on the control block's column.
            mask[(width - 1) / 2][0] = true;
        }
        // A one-wide column (or row) of a round form must not lose its ends.
        if (width <= 2 || height <= 2) {
            for (int u = 0; u < width; u++) {
                for (int v = 0; v < height; v++) {
                    mask[u][v] = true;
                }
            }
        }
        return mask;
    }

    public static boolean validSize(int width, int height) {
        return width >= MIN_SIZE && width <= MAX_SIZE && height >= MIN_SIZE && height <= MAX_SIZE;
    }
}
