package net.mavenmc.essentials.config;

/** How armor or hearts above 20 are shown (package G2, owner decision 2026-12-12). */
public enum BarDisplay {
    /** Another row directly above, as vanilla does with more than 10 hearts. */
    CLASSIC,
    /** One row for the current layer, with "2x", "3x" … to its left. */
    COMPRESSED,
    /** One row; the second layer as a gold outline on the icons. */
    GOLDEN
}
