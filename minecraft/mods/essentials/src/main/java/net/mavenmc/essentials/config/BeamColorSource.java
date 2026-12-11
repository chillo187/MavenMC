package net.mavenmc.essentials.config;

/** Where the colour of a loot beam comes from. */
public enum BeamColorSource {
    /** Green, blue, purple, orange by value. */
    TIER,
    /** The item's own colour, from its texture; grey and white items keep the tier colour. */
    ITEM
}
