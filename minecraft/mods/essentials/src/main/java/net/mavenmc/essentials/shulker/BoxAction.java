package net.mavenmc.essentials.shulker;

/** What a click on or with a box does (as with vanilla bundles). */
public enum BoxAction {
    /** Left click with an item on a box: the item goes in. */
    INSERT_CARRIED,
    /** Right click with an empty hand on a box: the selected stack comes out onto the cursor. */
    EXTRACT_TO_CARRIED,
    /** Left click with a box on an item (also when dragging): the item goes in. */
    INSERT_SLOT,
    /** Right click with a box on an empty slot: the selected stack comes out into the slot. */
    EXTRACT_TO_SLOT
}
