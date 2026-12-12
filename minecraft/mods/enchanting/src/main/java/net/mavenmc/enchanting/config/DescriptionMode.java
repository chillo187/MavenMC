package net.mavenmc.enchanting.config;

/** When enchantment descriptions are shown in a tooltip (spec 3.1). */
public enum DescriptionMode {
    /** Always shown. */
    ALWAYS,
    /** Shown while Shift is held. */
    SHIFT,
    /** Never shown. */
    NEVER;

    /** Whether descriptions are shown right now. */
    public boolean shows(boolean shiftDown) {
        return this == ALWAYS || this == SHIFT && shiftDown;
    }

    /** Whether descriptions are hidden only because Shift is not held (then the hint line is useful). */
    public boolean waitsForShift(boolean shiftDown) {
        return this == SHIFT && !shiftDown;
    }
}
