package net.mavenmc.hud.layout;

/**
 * Screen point a HUD module is attached to. Offsets are measured from this point towards the inside of the
 * screen, so a module keeps its place when the window size or GUI scale changes.
 */
public enum Anchor {
    TOP_LEFT(0, 0),
    TOP_CENTER(1, 0),
    TOP_RIGHT(2, 0),
    MIDDLE_LEFT(0, 1),
    CENTER(1, 1),
    MIDDLE_RIGHT(2, 1),
    BOTTOM_LEFT(0, 2),
    BOTTOM_CENTER(1, 2),
    BOTTOM_RIGHT(2, 2);

    private final int column;
    private final int row;

    Anchor(int column, int row) {
        this.column = column;
        this.row = row;
    }

    /** 0 = left, 1 = centre, 2 = right. */
    public int column() {
        return column;
    }

    /** 0 = top, 1 = middle, 2 = bottom. */
    public int row() {
        return row;
    }

    /** The anchor in the given column (0–2) and row (0–2). */
    public static Anchor of(int column, int row) {
        return values()[row * 3 + column];
    }
}
