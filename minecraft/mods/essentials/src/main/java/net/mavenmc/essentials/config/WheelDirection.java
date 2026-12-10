package net.mavenmc.essentials.config;

/** What the mouse wheel does over a stack. */
public enum WheelDirection {
    /** Down moves items away, up fetches items. */
    NORMAL,
    /** Up moves items away, down fetches items. */
    INVERTED,
    /** Items move in the direction of the wheel, depending on which inventory is above. */
    BY_POSITION
}
