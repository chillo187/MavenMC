package net.mavenmc.essentials.mixin;

import net.mavenmc.essentials.stacking.StackSizes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Mixin justification: the stack size of potions and stews must follow the server's setting at run time (and stay 1
 * on servers without the mod); Fabric's default component event is applied once at start-up only. In 26.3 the method
 * is a default of {@link ItemInstance}, so {@code ItemStack} gets its own, which falls back to that default. A stack
 * size set explicitly on the stack (data packs, commands) is kept.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin implements ItemInstance {
    @Override
    public int getMaxStackSize() {
        int size = StackSizes.of(((ItemStack) (Object) this).getItem());
        if (size > 1 && getOrDefault(DataComponents.MAX_STACK_SIZE, 1) == 1) {
            return size;
        }
        return ItemInstance.super.getMaxStackSize();
    }
}
