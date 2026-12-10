package net.mavenmc.backpacks;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** Moves one stack from the worn backpack into an empty hand slot ({@link RefillFromBackpackPayload}). */
public final class BackpackRefill {
    private BackpackRefill() {
    }

    /** Returns true if a stack was moved; the slot must be a hotbar slot or the off hand and must be empty. */
    public static boolean refill(ServerPlayer player, int slot, ItemStack template) {
        if (template.isEmpty() || !(slot >= 0 && slot < Inventory.getSelectionSize() || slot == Inventory.SLOT_OFFHAND)
                || player.isSpectator() || !player.getInventory().getItem(slot).isEmpty()) {
            return false;
        }
        ItemStack worn = BackSlot.worn(player);
        if (!(worn.getItem() instanceof BackpackItem)) {
            return false;
        }
        int size = BackpackSlots.unlocked(worn);
        NonNullList<ItemStack> items = NonNullList.withSize(BackpackSlots.MAX, ItemStack.EMPTY);
        worn.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
        for (int i = 0; i < size; i++) {
            ItemStack stack = items.get(i);
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, template)) {
                player.getInventory().setItem(slot, stack.split(stack.getMaxStackSize()));
                worn.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
                return true;
            }
        }
        return false;
    }
}
