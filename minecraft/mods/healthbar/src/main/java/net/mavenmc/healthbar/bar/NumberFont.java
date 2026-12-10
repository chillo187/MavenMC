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
    /**
     * Bold italic digits with a light-to-dark shade, a dark outline and a drop shadow – the punchy look of RPG damage
     * numbers, readable on any background (replaced the plain "Outline" font, owner feedback 2026-12-10).
     */
    IMPACT("impact");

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
