package net.mavenmc.essentials.config;

/** Which dropped items get a loot beam. */
public enum BeamMode {
    /** Items of the item table, of a rarity above common, and enchanted items. */
    VALUABLE,
    /** Also every other item, with a white beam. */
    ALL
}
