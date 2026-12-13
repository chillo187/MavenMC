package net.mavenmc.enchanting.table;

import net.minecraft.world.inventory.DataSlot;

/**
 * Implemented by the enchanting menu (mixin), both values synced to the client: the bookshelf count chosen with
 * the slider plus one (0 = not moved, all bookshelves count) and the highest count the table offers.
 */
public interface LevelChoiceHolder {
    DataSlot trueEnchanting$chosenShelves();

    DataSlot trueEnchanting$maxShelves();
}
