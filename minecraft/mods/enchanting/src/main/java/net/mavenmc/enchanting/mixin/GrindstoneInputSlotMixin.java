package net.mavenmc.enchanting.mixin;

import net.mavenmc.enchanting.network.Rules;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Both grindstone input slots accept a plain book for disenchanting (spec 3.3, like Grind Enchantments).
 * Why a mixin: the slots are anonymous classes of the grindstone menu that only take damageable or enchanted
 * items.
 */
@Mixin(targets = {"net.minecraft.world.inventory.GrindstoneMenu$2", "net.minecraft.world.inventory.GrindstoneMenu$3"})
abstract class GrindstoneInputSlotMixin extends Slot {
    private GrindstoneInputSlotMixin(Container container, int slot, int x, int y) {
        super(container, slot, x, y);
    }

    @Inject(method = "mayPlace", at = @At("RETURN"), cancellable = true)
    private void trueEnchanting$acceptBooks(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && stack.is(Items.BOOK) && Rules.current().grindEnabled()) {
            cir.setReturnValue(true);
        }
    }
}
