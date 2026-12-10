package net.mavenmc.essentials.shulker;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ShulkerBoxBlock;

/** Items that can be used like a container from the inventory (package E5). */
public enum BoxKind {
    NONE,
    /** Any shulker box; the contents are in the item. */
    SHULKER,
    /** The player's own ender chest contents, reached through any ender chest item. */
    ENDER_CHEST;

    public static BoxKind of(ItemStack stack) {
        if (stack.getItem() instanceof BlockItem block && block.getBlock() instanceof ShulkerBoxBlock) {
            return SHULKER;
        }
        return stack.is(Items.ENDER_CHEST) ? ENDER_CHEST : NONE;
    }

    /** Whether the item may go into this kind of box (as in vanilla: no shulker box into a shulker box). */
    public boolean accepts(ItemStack stack) {
        return switch (this) {
            case NONE -> false;
            case SHULKER -> stack.getItem().canFitInsideContainerItems();
            case ENDER_CHEST -> true;
        };
    }
}
