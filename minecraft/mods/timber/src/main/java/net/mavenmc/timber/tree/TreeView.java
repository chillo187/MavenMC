package net.mavenmc.timber.tree;

/** Read-only view of the blocks around a tree, so the scan logic can be tested without a world. */
public interface TreeView {
    enum Kind {
        /** A log that may be felled (natural, i.e. not placed by a player). */
        LOG,
        /** Leaves that grew naturally (not placed by a player). */
        NATURAL_LEAVES,
        /** Anything else, including player-placed logs and leaves. */
        OTHER
    }

    Kind kind(int x, int y, int z);

    /** Vanilla leaf "distance" to the nearest log (1–7); only called for {@link Kind#NATURAL_LEAVES}. */
    int leafDistance(int x, int y, int z);
}
