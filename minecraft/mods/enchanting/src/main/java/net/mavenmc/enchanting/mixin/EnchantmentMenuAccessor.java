package net.mavenmc.enchanting.mixin;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.EnchantmentMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

/** Access to the enchanting table's slots, seed, random and offer list for reroll and level choice (spec 3.2). */
@Mixin(EnchantmentMenu.class)
public interface EnchantmentMenuAccessor {
    @Accessor("enchantSlots")
    Container trueEnchanting$enchantSlots();

    @Accessor("enchantmentSeed")
    DataSlot trueEnchanting$enchantmentSeed();

    @Accessor("random")
    RandomSource trueEnchanting$random();

    @Invoker("getEnchantmentList")
    List<EnchantmentInstance> trueEnchanting$getEnchantmentList(RegistryAccess registries, ItemStack item, int slot, int cost);
}
