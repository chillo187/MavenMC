package net.mavenmc.healthbar.bar;

/**
 * Font of the damage numbers (HB6, spec 25). The two own fonts are bitmap fonts drawn by
 * {@code tools/healthbar/make_number_fonts.py} ({@code assets/true_healthbar/font/<id>.json}); characters they lack
 * fall back to the vanilla font.
 */
public enum NumberFont {
    /** The vanilla Minecraft font (as before). */
    VANILLA(null),
    /** Thick 2-pixel strokes, flat (owner screenshot 2026-12-10). */
    BLOCKY("blocky"),
    /** Thin classic digits with a dark outline, readable on bright and dark backgrounds. */
    OUTLINE("outline");

    private final String id;

    NumberFont(String id) {
        this.id = id;
    }

    /** Font id in the true_healthbar namespace, or null for the vanilla font. */
    public String id() {
        return this.id;
    }

    public NumberFont next(int direction) {
        NumberFont[] all = values();
        return all[Math.floorMod(ordinal() + direction, all.length)];
    }
}
