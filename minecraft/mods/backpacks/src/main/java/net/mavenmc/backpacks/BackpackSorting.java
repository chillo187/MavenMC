package net.mavenmc.backpacks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/**
 * Sort button (rework R2): merges equal stacks and orders the unlocked slots by item id, then by count (largest
 * first). Locked slots are never touched.
 */
public final class BackpackSorting {
    private BackpackSorting() {
    }

    public static void sort(Container container, int unlocked) {
        int size = Math.min(unlocked, container.getContainerSize());
        List<ItemStack> merged = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack rest = stack.copy();
            for (ItemStack target : merged) {
                if (rest.isEmpty()) {
                    break;
                }
                if (ItemStack.isSameItemSameComponents(target, rest) && target.getCount() < target.getMaxStackSize()) {
                    int move = Math.min(rest.getCount(), target.getMaxStackSize() - target.getCount());
                    target.grow(move);
                    rest.shrink(move);
                }
            }
            if (!rest.isEmpty()) {
                merged.add(rest);
            }
        }
        merged.sort(Comparator.comparing((ItemStack stack) -> BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())
                .thenComparing(Comparator.comparingInt(ItemStack::getCount).reversed()));
        for (int i = 0; i < size; i++) {
            container.setItem(i, i < merged.size() ? merged.get(i) : ItemStack.EMPTY);
        }
        container.setChanged();
    }
}
