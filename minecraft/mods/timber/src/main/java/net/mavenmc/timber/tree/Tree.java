package net.mavenmc.timber.tree;

import java.util.List;

/**
 * Result of a tree scan.
 *
 * @param logs   logs of the tree except the chopped one, highest first
 * @param leaves natural leaves that belong to this tree (not to a neighbouring tree)
 */
public record Tree(List<Pos> logs, List<Pos> leaves) {
    public Tree {
        logs = List.copyOf(logs);
        leaves = List.copyOf(leaves);
    }

    /** Block position without Minecraft types. */
    public record Pos(int x, int y, int z) {
    }
}
