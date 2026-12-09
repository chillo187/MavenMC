package net.mavenmc.healthbar.bar;

/**
 * Colour of the boss name above the boss bar (HB3e, spec 20). {@link #AUTO} keeps the colour of the chosen style
 * (vanilla white, EEEAB blue, the own frames their style colour); the others are the Minecraft chat colours.
 */
public enum NameColor {
    AUTO(-1),
    WHITE(0xFFFFFF),
    GRAY(0xAAAAAA),
    YELLOW(0xFFFF55),
    GOLD(0xFFAA00),
    RED(0xFF5555),
    DARK_RED(0xAA0000),
    GREEN(0x55FF55),
    AQUA(0x55FFFF),
    BLUE(0x5555FF),
    LIGHT_PURPLE(0xFF55FF),
    DARK_PURPLE(0xAA00AA);

    private final int rgb;

    NameColor(int rgb) {
        this.rgb = rgb;
    }

    /** RGB of this colour; for {@link #AUTO} the given style colour (-1 = colour of the name component). */
    public int rgb(int styleColor) {
        return this == AUTO ? styleColor : this.rgb;
    }

    public NameColor next(int direction) {
        NameColor[] all = values();
        return all[Math.floorMod(ordinal() + direction, all.length)];
    }
}
