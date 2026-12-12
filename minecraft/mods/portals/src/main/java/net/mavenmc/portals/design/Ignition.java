package net.mavenmc.portals.design;

/**
 * How a finished blueprint is opened (TP8h, owner decision 2026-12-12; methods as in Custom Portal API: fire, item,
 * fluid). "Build directly" opens at once; obsidian portals in the world keep vanilla fire.
 */
public enum Ignition {
    /** Flint and steel, fire charge, any fire inside the frame (default). */
    FIRE,
    /** Right-click the finished frame with a chosen item; one item is used up in survival. */
    ITEM,
    /** Pour water into the finished frame; the bucket is emptied in survival. */
    WATER,
    /** Pour lava into the finished frame; the bucket is emptied in survival. */
    LAVA,
    /** Opens by itself as soon as the last frame block is set. */
    AUTOMATIC;

    public static final String DEFAULT_ITEM = "minecraft:ender_eye";

    public static Ignition of(int ordinal) {
        return values()[Math.floorMod(ordinal, values().length)];
    }
}
