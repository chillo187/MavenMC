package net.mavenmc.essentials.config;

/** Color of the star on new items. */
public enum MarkerColor {
    GOLD(0xFFFFCC33),
    WHITE(0xFFFFFFFF),
    CYAN(0xFF33E0FF),
    RED(0xFFFF4444),
    /** The color of the item's name (rarity); ordinary items are white. */
    ITEM_NAME(0xFFFFFFFF);

    private final int argb;

    MarkerColor(int argb) {
        this.argb = argb;
    }

    /** The fixed color; for {@link #ITEM_NAME} the one of names without a color. */
    public int argb() {
        return argb;
    }
}
