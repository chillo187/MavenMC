package net.mavenmc.enchanting.effect;

import java.util.List;
import java.util.ListIterator;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * Auto Smelt (spec 3.5 #11): block drops mined with an Auto Smelt pickaxe come out as a furnace would make them
 * (the game's own smelting recipes, so other mods' ores work too). Drops without a smelting recipe stay. Already
 * smelted drops (e.g. by True Accessories' Pickaxe Heater) have no recipe and are not smelted again.
 */
public final class AutoSmelt {
    private AutoSmelt() {
    }

    /** Fabric MODIFY_DROPS: only block drops (they have a block state and a tool). */
    public static void smeltDrops(LootContext context, List<ItemStack> drops) {
        if (context.getOptional(LootContextParams.BLOCK_STATE) == null
                || !(context.getOptional(LootContextParams.TOOL) instanceof ItemStack tool)
                || TrueEnchantments.level(tool, TrueEnchantments.AUTO_SMELT) <= 0) {
            return;
        }
        for (ListIterator<ItemStack> it = drops.listIterator(); it.hasNext(); ) {
            it.set(smelted(context.getLevel(), it.next()));
        }
    }

    /** The furnace result for the whole stack, or the stack itself when it cannot be smelted. */
    public static ItemStack smelted(ServerLevel level, ItemStack stack) {
        SingleRecipeInput input = new SingleRecipeInput(stack);
        return level.recipeAccess().getRecipeFor(RecipeType.SMELTING, input, level)
                .map(recipe -> recipe.value().assemble(input))
                .filter(result -> !result.isEmpty())
                .map(result -> result.copyWithCount(result.getCount() * stack.getCount()))
                .orElse(stack);
    }
}
