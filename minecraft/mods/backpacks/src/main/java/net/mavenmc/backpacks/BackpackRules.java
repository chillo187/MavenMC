package net.mavenmc.backpacks;

import net.minecraft.world.item.ItemStack;

/** Shared rules for what may go into a backpack. */
public final class BackpackRules {
    private BackpackRules() {
    }

    /** No backpack inside a backpack (owner decision 2026-12-05); everything else, shulker boxes included, may go in. */
    public static boolean mayStore(ItemStack stack) {
        return !(stack.getItem() instanceof BackpackItem);
    }
}
