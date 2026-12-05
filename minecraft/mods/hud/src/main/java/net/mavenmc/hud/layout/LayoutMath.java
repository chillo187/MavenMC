package net.mavenmc.hud.layout;

/** Converts between module layouts (anchor + offset) and screen rectangles. Pure maths, unit-tested. */
public final class LayoutMath {
    private LayoutMath() {
    }

    /** A rectangle on the screen in GUI pixels. */
    public record Rect(int x, int y, int width, int height) {
        public int right() {
            return x + width;
        }

        public int bottom() {
            return y + height;
        }

        public boolean contains(double px, double py) {
            return px >= x && px < right() && py >= y && py < bottom();
        }
    }

    /** Effective scale factor of a module (global HUD size × module size, both in percent). */
    public static float scaleFactor(int globalPercent, int modulePercent) {
        return globalPercent / 100f * (modulePercent / 100f);
    }

    /** Size of a module on screen after scaling (rounded up so nothing is cut off). */
    public static int scaled(int size, float factor) {
        return (int) Math.ceil(size * factor);
    }

    /**
     * Where a module of the given on-screen size is drawn. The result always lies inside the screen when the
     * module fits; a module bigger than the screen starts at the top-left edge.
     */
    public static Rect place(Anchor anchor, int offsetX, int offsetY, int width, int height, int screenWidth, int screenHeight) {
        int x = axisStart(anchor.column(), offsetX, width, screenWidth);
        int y = axisStart(anchor.row(), offsetY, height, screenHeight);
        return new Rect(x, y, width, height);
    }

    /**
     * The layout position for a module whose top-left corner was moved to {@code (x, y)}: the anchor is the
     * screen third that contains the module centre, the offset is measured from it. {@link #place} with the
     * result gives back the same rectangle (as long as it is inside the screen).
     */
    public static Position fromRect(int x, int y, int width, int height, int screenWidth, int screenHeight) {
        int column = third(x + width / 2.0, screenWidth);
        int row = third(y + height / 2.0, screenHeight);
        Anchor anchor = Anchor.of(column, row);
        return new Position(anchor, axisOffset(column, x, width, screenWidth), axisOffset(row, y, height, screenHeight));
    }

    /** Anchor and offsets of a module. */
    public record Position(Anchor anchor, int offsetX, int offsetY) {
    }

    private static int axisStart(int part, int offset, int size, int screen) {
        int start = switch (part) {
            case 0 -> offset;
            case 1 -> (screen - size) / 2 + offset;
            default -> screen - size - offset;
        };
        return size >= screen ? 0 : Math.clamp(start, 0, screen - size);
    }

    private static int axisOffset(int part, int start, int size, int screen) {
        return switch (part) {
            case 0 -> start;
            case 1 -> start - (screen - size) / 2;
            default -> screen - size - start;
        };
    }

    private static int third(double centre, int screen) {
        if (centre < screen / 3.0) {
            return 0;
        }
        return centre > screen * 2 / 3.0 ? 2 : 1;
    }
}
