package net.mavenmc.essentials.mixin;

import net.mavenmc.essentials.stacking.StackSizes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin justification: the stack size of potions and stews must follow the server's setting at run time (and stay 1
 * on servers without the mod); Fabric's default component event is applied once at start-up only. A stack size set
 * explicitly on the stack (data packs, commands) is kept.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    @Inject(method = "getMaxStackSize", at = @At("HEAD"), cancellable = true)
    private void trueEssentials$stackSize(CallbackInfoReturnable<Integer> cir) {
        ItemStack self = (ItemStack) (Object) this;
        int size = StackSizes.of(self.getItem());
        if (size > 1 && self.getOrDefault(DataComponents.MAX_STACK_SIZE, 1) == 1) {
            cir.setReturnValue(size);
        }
    }
}
