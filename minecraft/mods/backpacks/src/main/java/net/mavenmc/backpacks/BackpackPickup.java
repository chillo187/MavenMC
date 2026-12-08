package net.mavenmc.backpacks;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * Picking up items while a backpack is worn (owner decision 2026-12-05): an item that already has a stack in the
 * backpack goes into the backpack first; when the inventory is full – or always with the Magnet augment (R3) – free
 * backpack slots take anything else too.
 */
public final class BackpackPickup {
    private BackpackPickup() {
    }

    /** Moves as much of {@code stack} as the rules allow into the worn backpack; shrinks {@code stack}. */
    public static void insert(Player player, ItemStack stack) {
        ItemStack worn = BackSlot.worn(player);
        if (stack.isEmpty() || !(worn.getItem() instanceof BackpackItem) || !BackpackRules.mayStore(stack)) {
            return;
        }
        int size = BackpackSlots.unlocked(worn);
        NonNullList<ItemStack> items = NonNullList.withSize(BackpackSlots.MAX, ItemStack.EMPTY);
        worn.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
        boolean changed = false;
        for (ItemStack slot : items) {
            if (stack.isEmpty()) {
                break;
            }
            if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, stack) && slot.getCount() < slot.getMaxStackSize()) {
                int moved = Math.min(stack.getCount(), slot.getMaxStackSize() - slot.getCount());
                slot.grow(moved);
                stack.shrink(moved);
                changed = true;
            }
        }
        boolean inventoryFull = player.getInventory().getSlotWithRemainingSpace(stack) == -1
                && player.getInventory().getFreeSlot() == -1;
        // With the Magnet augment (R3) collected items go into the backpack first, otherwise only when the inventory is full.
        if (!stack.isEmpty() && (inventoryFull || BackpackAugment.active(worn, BackpackAugment.MAGNET))) {
            for (int i = 0; i < size && !stack.isEmpty(); i++) {
                if (items.get(i).isEmpty()) {
                    items.set(i, stack.split(stack.getMaxStackSize()));
                    changed = true;
                }
            }
        }
        if (changed) {
            worn.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
        }
    }
}
