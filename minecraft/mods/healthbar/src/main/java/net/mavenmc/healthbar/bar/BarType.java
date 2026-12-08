package net.mavenmc.healthbar.bar;

/**
 * The bar looks (spec section 13.2): own drawings of the same kind as the 14 types of the reference. Bars come from
 * {@code textures/gui/bars.png} (drawn by {@code tools/healthbar/make_bars.py}); heart types use the vanilla heart
 * sprites. Coordinates are texture pixels in the 256 × 256 atlas.
 */
public enum BarType {
    /** Red bar in a grey frame with pointed ends. */
    TYPE_1(Kind.BAR, new Part(0, 0, 126, 11), new Part(0, 12, 120, 7), new Part(0, 20, 120, 7), 3, 2, true),
    /** Light-green bar in the same frame. */
    TYPE_2(Kind.BAR, new Part(0, 28, 126, 11), new Part(0, 40, 120, 7), new Part(0, 48, 120, 7), 3, 2, true),
    /** Dark-red tube in an olive-gold frame. */
    TYPE_3(Kind.BAR, new Part(0, 56, 126, 12), new Part(0, 69, 120, 6), new Part(0, 76, 120, 6), 3, 3, true),
    /** Row of hearts, one heart per 2 health. */
    TYPE_4(Kind.HEART_ROW, null, null, null, 0, 0, false),
    /** Blue glossy bar in a gold frame. */
    TYPE_5(Kind.BAR, new Part(0, 83, 126, 12), new Part(0, 96, 120, 6), new Part(0, 103, 120, 6), 3, 3, true),
    /** Ornate gold rod with three gem nodes; a thin blue line and the gems show the health. */
    TYPE_6(Kind.BAR, new Part(0, 110, 126, 9), new Part(0, 120, 126, 9), new Part(0, 130, 126, 9), 0, 0, false),
    /** Flat red bar in a thick dark-brown frame, dark-teal empty part. */
    TYPE_7(Kind.BAR, new Part(0, 140, 126, 12), new Part(0, 153, 122, 8), new Part(0, 162, 122, 8), 2, 2, true),
    /** One big heart that empties from the right (horizontally). */
    TYPE_8(Kind.SINGLE_HEART, null, null, null, 2, 1, false),
    /** One big heart that empties from the top (vertically). */
    TYPE_9(Kind.SINGLE_HEART, null, null, null, 2, 0, false),
    /** Green segmented bar, short scale. */
    TYPE_10(Kind.BAR, new Part(128, 0, 106, 12), new Part(128, 13, 100, 6), new Part(128, 20, 100, 6), 3, 3, false),
    /** Green segmented bar, long scale. */
    TYPE_11(Kind.BAR, new Part(128, 27, 111, 12), new Part(128, 40, 105, 6), new Part(128, 47, 105, 6), 3, 3, false),
    /** Grey "ruler" bar, short scale. */
    TYPE_12(Kind.BAR, new Part(128, 54, 106, 12), new Part(128, 67, 100, 6), new Part(128, 74, 100, 6), 3, 3, false),
    /** Grey "ruler" bar, long scale. */
    TYPE_13(Kind.BAR, new Part(128, 81, 111, 12), new Part(128, 94, 105, 6), new Part(128, 101, 105, 6), 3, 3, false),
    /** Row of hearts like type 4, with the health text below. */
    TYPE_14(Kind.HEART_ROW, null, null, null, 0, 0, false),
    /** Health as a count with one heart: "8x ❤" (owner screenshot 2026-12-08). */
    TYPE_15(Kind.COUNTER, null, null, null, 0, 0, false);

    public enum Kind {
        BAR,
        HEART_ROW,
        SINGLE_HEART,
        /** Health number with an "x" and one heart. */
        COUNTER
    }

    /** A rectangle in the bar atlas. */
    public record Part(int u, int v, int width, int height) {
    }

    private final Kind kind;
    private final Part frame;
    private final Part fill;
    private final Part empty;
    /**
     * Bars: position of fill/empty inside the frame. Single hearts: size factor in {@code fillX}, {@code fillY} = 1
     * empties horizontally, 0 vertically.
     */
    private final int fillX;
    private final int fillY;
    private final boolean textInside;

    BarType(Kind kind, Part frame, Part fill, Part empty, int fillX, int fillY, boolean textInside) {
        this.kind = kind;
        this.frame = frame;
        this.fill = fill;
        this.empty = empty;
        this.fillX = fillX;
        this.fillY = fillY;
        this.textInside = textInside;
    }

    public Kind kind() {
        return kind;
    }

    public Part frame() {
        return frame;
    }

    public Part fill() {
        return fill;
    }

    public Part empty() {
        return empty;
    }

    public int fillX() {
        return fillX;
    }

    public int fillY() {
        return fillY;
    }

    /** Single heart that empties from the right instead of from the top. */
    public boolean horizontal() {
        return kind == Kind.SINGLE_HEART && fillY == 1;
    }

    /** The health text is drawn inside the bar (otherwise below it). */
    public boolean textInside() {
        return textInside;
    }

    /** Type number as shown to the player (1–15). */
    public int number() {
        return ordinal() + 1;
    }

    /** Next type, wrapping around (settings screen arrows). */
    public BarType next(int step) {
        BarType[] all = values();
        return all[Math.floorMod(ordinal() + step, all.length)];
    }
}
