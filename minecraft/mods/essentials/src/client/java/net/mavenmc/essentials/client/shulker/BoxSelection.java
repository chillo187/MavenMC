package net.mavenmc.essentials.client.shulker;

import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/** The box slot chosen with the mouse wheel, for the box under the mouse (menu slot). */
final class BoxSelection {
    private static int menuSlot = -1;
    private static int selected = -1;

    private BoxSelection() {
    }

    static void set(int slot, int boxSlot) {
        menuSlot = slot;
        selected = boxSlot;
    }

    static void clear() {
        menuSlot = -1;
        selected = -1;
    }

    /** The chosen box slot for this menu slot, or -1. */
    static int of(int slot) {
        return slot == menuSlot ? selected : -1;
    }

    /** The chosen box slot if the stack is the one under the mouse (tooltips may show a copy), or -1. */
    static int of(ItemStack stack) {
        var player = Minecraft.getInstance().player;
        if (player == null || menuSlot < 0) {
            return -1;
        }
        AbstractContainerMenu menu = player.containerMenu;
        return menuSlot < menu.slots.size() && ItemStack.matches(menu.slots.get(menuSlot).getItem(), stack) ? selected : -1;
    }
}
