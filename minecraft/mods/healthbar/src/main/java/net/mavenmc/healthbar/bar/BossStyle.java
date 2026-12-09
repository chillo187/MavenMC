package net.mavenmc.healthbar.bar;

/**
 * Look of the boss bars (HB3b–HB3d, spec 17–19). All positions are relative to the vanilla bar origin: bar centred
 * on x = 0, bar top at y = 0, the way the vanilla boss overlay places it.
 *
 * <ul>
 *   <li>{@link Kind#VANILLA}: the vanilla sprites.</li>
 *   <li>{@link Kind#BAREBONES}: the "Barebones Bossbars" resource pack (1.18 {@code gui/bars.png} layout: one background
 *       row and one progress row of 182x5 per colour, no notches).</li>
 *   <li>{@link Kind#EEEAB}: the two frames of "EEEAB's Mobs: Custom Bossbars" (189x35 frame plus a fill texture of the
 *       same size, drawn at the same offsets as the original mod; the fill is stored grey and tinted). Both frames
 *       already carry an emblem in the middle, so they take no boss head.</li>
 *   <li>{@link Kind#SHEET}: own frames drawn by {@code tools/healthbar/make_boss_frames.py} (256x96 sheet: background
 *       182x5 at v 0, grey fill 182x5 at v 5, frame 200x32 at v 16 with the bar at x 9, y 13, and at v 48 the 40x32
 *       rim of the middle socket that is drawn again over the head). The first six follow the style of L_Ender's
 *       Cataclysm boss bars without boss-specific parts, the last three are own designs.</li>
 * </ul>
 */
public enum BossStyle {
    VANILLA(Kind.VANILLA, 0, 0, 5, 19, -9, -1, 7),
    BAREBONES(Kind.BAREBONES, 0, 0, 5, 19, -9, -1, 7),
    IMMORTAL(Kind.EEEAB, -4, 189, 35, 37, -11, 0x348EBE, 23),
    NAMELESS_GUARDIAN(Kind.EEEAB, -8, 189, 35, 37, -11, 0x348EBE, 19),
    ENDER(Kind.SHEET, -13, 200, 32, 47, -23, 0xFF55FF, 14),
    INFERNO(Kind.SHEET, -13, 200, 32, 47, -23, 0xFFFF55, 14),
    ABYSS(Kind.SHEET, -13, 200, 32, 52, -23, 0xAA00AA, 19),
    NETHERITE(Kind.SHEET, -13, 200, 32, 47, -23, 0xFF5555, 14),
    ANCIENT(Kind.SHEET, -13, 200, 32, 47, -23, 0xFFAA00, 14),
    TEMPEST(Kind.SHEET, -13, 200, 32, 50, -22, 0x55FFFF, 18),
    ROYAL(Kind.SHEET, -13, 200, 32, 47, -23, 0xFFAA00, 14),
    BLOODMOON(Kind.SHEET, -13, 200, 32, 52, -23, 0xAA0000, 19),
    ARCANE(Kind.SHEET, -13, 200, 32, 47, -23, 0x5555FF, 14);

    /** How a style is drawn. */
    public enum Kind {
        VANILLA, BAREBONES, EEEAB, SHEET
    }

    /** Head window of the own frames: 12x12 at x -6, y -4 (the medallion is 20x20 at x -10, y -8). */
    public static final int SHEET_WINDOW_X = -6;
    public static final int SHEET_WINDOW_Y = -4;
    public static final int SHEET_WINDOW = 12;
    /** Vanilla/Barebones socket ({@code socket.png}): 16x16 at x -8, y -6, window 10x10 at x -5, y -3. */
    public static final int SOCKET_X = -8;
    public static final int SOCKET_Y = -6;
    public static final int SOCKET = 16;
    public static final int SOCKET_WINDOW_X = -5;
    public static final int SOCKET_WINDOW_Y = -3;
    public static final int SOCKET_WINDOW = 10;

    private final Kind kind;
    private final int textureY;
    private final int textureWidth;
    private final int height;
    private final int step;
    private final int nameY;
    private final int nameColor;
    private final int textY;

    BossStyle(Kind kind, int textureY, int textureWidth, int height, int step, int nameY, int nameColor, int textY) {
        this.kind = kind;
        this.textureY = textureY;
        this.textureWidth = textureWidth;
        this.height = height;
        this.step = step;
        this.nameY = nameY;
        this.nameColor = nameColor;
        this.textY = textY;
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

    /** Name colour as RGB, or -1 for the colour of the name component (vanilla). */
    public int nameColor() {
        return this.nameColor;
    }

    public boolean framed() {
        return this.textureWidth > 0;
    }

    /** Whether the style has a socket for the boss head (EEEAB frames bring their own emblem). */
    public boolean takesHead() {
        return this.kind != Kind.EEEAB;
    }

    /** True when the vanilla-style socket is added around the head (the own frames have it built in). */
    private boolean addsSocket(boolean head) {
        return head && (this.kind == Kind.VANILLA || this.kind == Kind.BAREBONES);
    }

    /** Y of the boss name: vanilla {@code y - 9}, EEEAB {@code getY() - 11}, own frames above their ornaments. */
    public int nameY(boolean head) {
        return addsSocket(head) ? SOCKET_Y - 10 : this.nameY;
    }

    /** Y of the optional health text, just below the frame (or the socket). */
    public int textY(boolean head) {
        return addsSocket(head) ? SOCKET_Y + SOCKET + 1 : this.textY;
    }

    /**
     * Distance to the next bar at 100 %: vanilla 10 + 9 = 19, EEEAB {@code setIncrement(35 + 2)}, plus the room for
     * the extras of True HealthBar (health text, vanilla socket).
     */
    public int step(boolean text, boolean head) {
        if (addsSocket(head)) {
            return textY(true) + (text ? 7 : 0) + 1 - nameY(true);
        }
        if (!text) {
            return this.step;
        }
        return this.step + (framed() ? 6 : 0);
    }

    /** The next style in the list (wraps around), for the arrow buttons. */
    public BossStyle next(int direction) {
        BossStyle[] all = values();
        return all[Math.floorMod(ordinal() + direction, all.length)];
    }
}
