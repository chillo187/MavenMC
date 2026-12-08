package net.mavenmc.healthbar.bar;

/**
 * Look of the boss bars (HB3b, spec 17). All positions are relative to the vanilla bar origin: bar centred on x = 0,
 * bar top at y = 0, the way the vanilla boss overlay places it.
 *
 * <ul>
 *   <li>{@link #VANILLA}: the vanilla sprites.</li>
 *   <li>{@link #BAREBONES}: the "Barebones Bossbars" resource pack (1.18 {@code gui/bars.png} layout: one background
 *       row and one progress row of 182x5 per colour, no notches).</li>
 *   <li>{@link #IMMORTAL} / {@link #NAMELESS_GUARDIAN}: the two frames of "EEEAB's Mobs: Custom Bossbars"
 *       (189x35 frame plus a fill texture of the same size, drawn at the same offsets as the original mod).</li>
 * </ul>
 */
public enum BossStyle {
    VANILLA(0, 0, 182, 5, 19, -9, -1, 7, 2, 10),
    BAREBONES(0, 0, 182, 5, 19, -9, -1, 7, 2, 10),
    IMMORTAL(-4, 189, 189, 35, 37, -11, 0x348EBE, 23, 2, 10),
    NAMELESS_GUARDIAN(-8, 189, 189, 35, 37, -11, 0x348EBE, 19, 7, 16);

    private final int textureY;
    private final int textureWidth;
    private final int width;
    private final int height;
    private final int step;
    private final int nameY;
    private final int nameColor;
    private final int textY;
    private final int headY;
    private final int headSize;

    BossStyle(int textureY, int textureWidth, int width, int height, int step, int nameY, int nameColor, int textY,
              int headY, int headSize) {
        this.textureY = textureY;
        this.textureWidth = textureWidth;
        this.width = width;
        this.height = height;
        this.step = step;
        this.nameY = nameY;
        this.nameColor = nameColor;
        this.textY = textY;
        this.headY = headY;
        this.headSize = headSize;
    }

    /** Top of the frame texture relative to the bar origin (EEEAB: {@code getY() - 4} / {@code - 8}). */
    public int textureY() {
        return this.textureY;
    }

    /** Frame texture width (EEEAB textures are 189 wide); 0 for the 182-wide sprite styles. */
    public int textureWidth() {
        return this.textureWidth;
    }

    /** Drawn width: 182 like vanilla, 189 for the EEEAB frames. */
    public int width() {
        return this.width;
    }

    public int height() {
        return this.height;
    }

    /** Distance to the next boss bar at 100 %: vanilla 10 + 9 = 19, EEEAB {@code setIncrement(35 + 2)}. */
    public int step() {
        return this.step;
    }

    /** Y of the boss name: vanilla {@code y - 9}, EEEAB {@code getY() - 11}. */
    public int nameY() {
        return this.nameY;
    }

    /** Name colour as RGB, or -1 for the colour of the name component (vanilla). EEEAB draws 0x348EBE. */
    public int nameColor() {
        return this.nameColor;
    }

    /** Y of the optional health text, just below the frame. */
    public int textY() {
        return this.textY;
    }

    /** Centre y of the boss head box (on the middle ornament of the frame). */
    public int headY() {
        return this.headY;
    }

    /** Edge length of the boss head box in GUI pixels at 100 %. */
    public int headSize() {
        return this.headSize;
    }

    /**
     * Distance to the next bar with the extras of True HealthBar: the health text (the EEEAB frames end just above the
     * next name, so the text needs 6 more pixels) and the head (it reaches below the thin bars, the text moves under it).
     */
    public int step(boolean text, boolean head) {
        if (!text) {
            return this.step;
        }
        return this.step + (framed() ? 6 : head ? 3 : 0);
    }

    /** Y of the health text: under the head when the head reaches below the bar. */
    public int textY(boolean head) {
        return head ? Math.max(this.textY, this.headY + (this.headSize + 1) / 2 + 1) : this.textY;
    }

    public boolean framed() {
        return this.textureWidth > 0;
    }

    /** The next style in the list (wraps around), for the ◀ ▶ buttons. */
    public BossStyle next(int direction) {
        BossStyle[] all = values();
        return all[Math.floorMod(ordinal() + direction, all.length)];
    }
}
