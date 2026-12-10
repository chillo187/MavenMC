package net.mavenmc.essentials.inventory;

/** What the sort key and the inventory buttons can do. */
public enum InventoryAction {
    /** Merge equal stacks and put them in order. */
    SORT,
    /** Move every stack whose item already lies on the other side. */
    TRANSFER_MATCHING,
    /** Move everything that fits. */
    TRANSFER_ALL
}
