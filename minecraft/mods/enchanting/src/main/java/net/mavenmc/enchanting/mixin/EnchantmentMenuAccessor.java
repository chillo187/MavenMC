package net.mavenmc.enchanting.mixin;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.EnchantmentMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Read access to the enchanting table's slots and offer seed for the reroll (spec 3.2); no behaviour change. */
@Mixin(EnchantmentMenu.class)
public interface EnchantmentMenuAccessor {
    @Accessor("enchantSlots")
    Container trueEnchanting$enchantSlots();

    @Accessor("enchantmentSeed")
    DataSlot trueEnchanting$enchantmentSeed();
}
