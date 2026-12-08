package net.mavenmc.accessories;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/**
 * Pickaxe Heater (S2, owner decision 2026-12-08): raw materials dropped by ores the wearer mines are smelted, with
 * the furnace experience. Port of Artifacts' {@code ArtifactHooks.applySmeltOresAbility} (MIT); ores and raw
 * materials by the common {@code c:} tags, so modded ores work too.
 */
public final class AutoSmelt {
    static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores"));
    static final TagKey<Item> RAW_MATERIALS = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "raw_materials"));

    private AutoSmelt() {
    }

    public static ObjectArrayList<ItemStack> apply(ObjectArrayList<ItemStack> drops, LootContext context) {
        Entity breaker = context.getOptionalParameter(LootContextParams.THIS_ENTITY);
        BlockState state = context.getOptionalParameter(LootContextParams.BLOCK_STATE);
        Vec3 origin = context.getOptionalParameter(LootContextParams.ORIGIN);
        if (!(breaker instanceof LivingEntity living) || state == null || origin == null || !state.is(ORES)
                || !AccessoryAbilities.has(living, Ability.AUTO_SMELT)) {
            return drops;
        }
        ServerLevel level = context.getLevel();
        float experience = 0;
        ObjectArrayList<ItemStack> result = new ObjectArrayList<>(drops.size());
        for (ItemStack stack : drops) {
            ItemStack smelted = stack;
            if (stack.is(RAW_MATERIALS)) {
                SingleRecipeInput input = new SingleRecipeInput(stack);
                Optional<RecipeHolder<SmeltingRecipe>> recipe = level.recipeAccess().getRecipeFor(RecipeType.SMELTING, input, level);
                if (recipe.isPresent()) {
                    ItemStack output = recipe.get().value().assemble(input);
                    if (!output.isEmpty()) {
                        smelted = output.copyWithCount(output.getCount() * stack.getCount());
                        experience += recipe.get().value().experience() * stack.getCount();
                    }
                }
            }
            result.add(smelted);
        }
        // Furnace rule: the fractional part is a chance for one more point.
        int whole = Mth.floor(experience);
        if (level.getRandom().nextFloat() < experience - whole) {
            whole++;
        }
        if (whole > 0) {
            ExperienceOrb.award(level, origin, whole);
        }
        return result;
    }
}
