package net.mavenmc.portals.destination;

/** Where a portal leads (TP5a/TP6a), chosen in the designer's "Destination" row. */
public enum DestinationMode {
    /** Overworld ↔ nether as in vanilla, same colour = counterpart, Smart Return, fixed links. */
    STANDARD,
    /** The other portal with the same 4-digit code (TP8b). */
    FREQUENCY,
    /** A fixed place (coordinates and view direction), in any dimension, without a counterpart portal. */
    POSITION,
    /** A hub: stepping in opens a list of targets to choose from (TP6a). */
    NETWORK;

    public static DestinationMode of(int ordinal) {
        return values()[Math.floorMod(ordinal, values().length)];
    }
}
