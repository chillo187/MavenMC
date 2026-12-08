package net.mavenmc.healthbar.bar;

/**
 * Look of the boss bars (HB3b/HB3c, spec 17/18). All positions are relative to the vanilla bar origin: bar centred on
 * x = 0, bar top at y = 0, the way the vanilla boss overlay places it.
 *
 * <ul>
 *   <li>{@link Kind#VANILLA}: the vanilla sprites.</li>
 *   <li>{@link Kind#BAREBONES}: the "Barebones Bossbars" resource pack (1.18 {@code gui/bars.png} layout: one background
 *       row and one progress row of 182x5 per colour, no notches).</li>
 *   <li>{@link Kind#EEEAB}: the two frames of "EEEAB's Mobs: Custom Bossbars" (189x35 frame plus a fill texture of the
 *       same size, drawn at the same offsets as the original mod).</li>
 *   <li>{@link Kind#SHEET}: own frames drawn by {@code tools/healthbar/make_boss_frames.py} (256x64 sheet: background
 *       182x5 at v 0, fill 182x5 at v 5, frame 200x32 at v 16, the bar lies at x 9, y 13 of the frame). The first
 *       seven follow the style of L_Ender's Cataclysm boss bars without boss-specific parts, the last five are own
 *       designs. Name colours are the Cataclysm-style chat colours.</li>
 * </ul>
 */
public enum BossStyle {
    VANILLA(Kind.VANILLA, 0, 0, 5, 19, -9, -1, 7, 2, 10),
    BAREBONES(Kind.BAREBONES, 0, 0, 5, 19, -9, -1, 7, 2, 10),
    IMMORTAL(Kind.EEEAB, -4, 189, 35, 37, -11, 0x348EBE, 23, 2, 10),
    NAMELESS_GUARDIAN(Kind.EEEAB, -8, 189, 35, 37, -11, 0x348EBE, 19, 7, 16),
    ENDER(Kind.SHEET, -13, 200, 32, 42, -19, 0xFF55FF, 13, 2, 12),
    INFERNO(Kind.SHEET, -13, 200, 32, 42, -20, 0xFFFF55, 12, 2, 12),
    SOULFIRE(Kind.SHEET, -13, 200, 32, 42, -20, 0x00AAAA, 12, 2, 12),
    ABYSS(Kind.SHEET, -13, 200, 32, 42, -18, 0xAA00AA, 14, 2, 14),
    NETHERITE(Kind.SHEET, -13, 200, 32, 34, -15, 0xFF5555, 9, 2, 12),
    ANCIENT(Kind.SHEET, -13, 200, 32, 42, -19, 0xFFAA00, 13, 2, 14),
    TEMPEST(Kind.SHEET, -13, 200, 32, 40, -18, 0x55FFFF, 12, 2, 14),
    ROYAL(Kind.SHEET, -13, 200, 32, 47, -23, 0xFFAA00, 14, 2, 12),
    FROST(Kind.SHEET, -13, 200, 32, 46, -20, 0x55FFFF, 16, 2, 14),
    VERDANT(Kind.SHEET, -13, 200, 32, 43, -20, 0x55FF55, 13, 2, 14),
    BLOODMOON(Kind.SHEET, -13, 200, 32, 44, -21, 0xAA0000, 13, 2, 12),
    ARCANE(Kind.SHEET, -13, 200, 32, 43, -23, 0x5555FF, 10, 2, 14);

    /** How a style is drawn. */
    public enum Kind {
        VANILLA, BAREBONES, EEEAB, SHEET
    }

    private final Kind kind;
    private final int textureY;
    private final int textureWidth;
    private final int height;
    private final int step;
    private final int nameY;
    private final int nameColor;
    private final int textY;
    private final int headY;
    private final int headSize;

    BossStyle(Kind kind, int textureY, int textureWidth, int height, int step, int nameY, int nameColor, int textY,
              int headY, int headSize) {
        this.kind = kind;
        this.textureY = textureY;
        this.textureWidth = textureWidth;
        this.height = height;
        this.step = step;
        this.nameY = nameY;
        this.nameColor = nameColor;
        this.textY = textY;
        this.headY = headY;
        this.headSize = headSize;
    }

    public Kind kind() {
        return this.kind;
    }

    /** Top of the frame texture relative to the bar origin (EEEAB: {@code getY() - 4} / {@code - 8}). */
    public int textureY() {
        return this.textureY;
    }

    /** Frame texture width (EEEAB 189, own frames 200); 0 for the 182-wide sprite styles. */
    public int textureWidth() {
        return this.textureWidth;
    }

    /** Frame height (EEEAB 35, own frames 32). */
    public int height() {
        return this.height;
    }

    /** Distance to the next boss bar at 100 %: vanilla 10 + 9 = 19, EEEAB {@code setIncrement(35 + 2)}. */
    public int step() {
        return this.step;
    }

    /** Y of the boss name: vanilla {@code y - 9}, EEEAB {@code getY() - 11}, own frames just above the frame. */
    public int nameY() {
        return this.nameY;
    }

    /** Name colour as RGB, or -1 for the colour of the name component (vanilla). */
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
     * Distance to the next bar with the extras of True HealthBar: the health text (the framed styles end just above
     * the next name, so the text needs 6 more pixels) and the head (it reaches below the thin bars, the text moves
     * under it).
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

    /** The next style in the list (wraps around), for the arrow buttons. */
    public BossStyle next(int direction) {
        BossStyle[] all = values();
        return all[Math.floorMod(ordinal() + direction, all.length)];
    }
}
