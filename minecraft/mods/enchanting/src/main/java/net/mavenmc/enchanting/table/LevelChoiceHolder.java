package net.mavenmc.enchanting.table;

import net.minecraft.world.inventory.DataSlot;

/** Implemented by the enchanting menu (mixin): chosen level (0 = vanilla) and the table's maximum, both synced. */
public interface LevelChoiceHolder {
    DataSlot trueEnchanting$chosenLevel();

    DataSlot trueEnchanting$maxLevel();
}
