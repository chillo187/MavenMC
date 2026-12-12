package net.mavenmc.portals.design;

import net.minecraft.core.Direction;

/** How a new portal stands (TP8f): across the north–south line, across the east–west line, or lying on the floor. */
public enum PortalOrientation {
    /** Portal plane along the x axis: you look into it facing north or south. */
    NORTH_SOUTH,
    /** Portal plane along the z axis: you look into it facing east or west. */
    EAST_WEST,
    LYING;

    /** The orientation you look straight into when facing {@code facing} (owner decision B: view direction). */
    public static PortalOrientation facing(Direction facing) {
        return facing.getAxis() == Direction.Axis.Z ? NORTH_SOUTH : EAST_WEST;
    }
}
