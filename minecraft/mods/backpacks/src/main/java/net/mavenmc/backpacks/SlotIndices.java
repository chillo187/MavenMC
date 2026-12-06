package net.mavenmc.backpacks;

import net.minecraft.world.inventory.AbstractContainerMenu;

/** Keeps every slot id equal to its position in the menu (see AbstractContainerMenuMixin). */
public final class SlotIndices {
    private SlotIndices() {
    }

    public static void fix(AbstractContainerMenu menu) {
        for (int i = 0; i < menu.slots.size(); i++) {
            menu.slots.get(i).index = i;
        }
    }
}
