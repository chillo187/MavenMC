package net.mavenmc.backpacks;

import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** One slot of the side panel; active only while a backpack with this many slots is worn and the panel is shown. */
public final class WornBackpackSlot extends Slot {
    /** Panel layout: columns of slots, left of the inventory (owner decision 2026-12-05). */
    public static final int COLUMNS = 6;
    /** Panel width in GUI pixels (slots + 7 px border on each side); the panel ends 2 px left of the inventory. */
    public static final int PANEL_WIDTH = COLUMNS * 18 + 14;
    public static final int PANEL_X = -PANEL_WIDTH - 2;

    private final WornBackpackContainer backpack;

    public WornBackpackSlot(WornBackpackContainer backpack, int slot) {
        super(backpack, slot, PANEL_X + 8 + (slot % COLUMNS) * 18, 8 + (slot / COLUMNS) * 18);
        this.backpack = backpack;
    }

    @Override
    public boolean isActive() {
        return getContainerSlot() < backpack.getContainerSize() && BackpackPanel.visible;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return isActive() && BackpackRules.mayStore(stack);
    }

    /** Rows the panel shows for a backpack with the given number of slots. */
    public static int rows(int slots) {
        return (slots + COLUMNS - 1) / COLUMNS;
    }
}
