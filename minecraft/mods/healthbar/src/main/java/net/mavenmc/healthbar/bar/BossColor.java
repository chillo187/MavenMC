package net.mavenmc.healthbar.bar;

/**
 * Colour of the boss bars (HB3d, spec 19). {@link #AUTO} keeps the vanilla colour the game gives the bar (Wither
 * purple, Ender Dragon pink, raid red, ...); the others force one colour for every bar. The order is the vanilla
 * {@code BossEvent.BossBarColor} order, so {@code ordinal() - 1} is the vanilla colour index.
 */
public enum BossColor {
    AUTO(0),
    PINK(0xF04CC8),
    BLUE(0x22A8F0),
    RED(0xF03C3C),
    GREEN(0x3CDC3C),
    YELLOW(0xF0DC28),
    PURPLE(0xB44CF0),
    WHITE(0xF0F0F0);

    private final int rgb;

    BossColor(int rgb) {
        this.rgb = rgb;
    }

    /** Tint for the grey fill textures (own frames, EEEAB fills). */
    public int rgb() {
        return this.rgb;
    }

    /** The colour of a vanilla colour index (0 = pink ... 6 = white). */
    public static BossColor ofVanilla(int index) {
        BossColor[] all = values();
        return all[Math.clamp(index + 1, 1, all.length - 1)];
    }

    /** This colour, or the vanilla colour of the bar for {@link #AUTO}. */
    public BossColor resolve(int vanillaIndex) {
        return this == AUTO ? ofVanilla(vanillaIndex) : this;
    }

    /** Vanilla colour index (0 = pink ... 6 = white); not valid for {@link #AUTO}. */
    public int vanillaIndex() {
        return ordinal() - 1;
    }

    public BossColor next(int direction) {
        BossColor[] all = values();
        return all[Math.floorMod(ordinal() + direction, all.length)];
    }
}
