package net.mavenmc.accessories;

import java.util.List;
import net.minecraft.advancements.predicates.entity.EntityFlagsPredicate;
import net.minecraft.advancements.predicates.entity.EntityPredicate;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableSource;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.Foods;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.SmeltItemFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemEntityPropertyCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemKilledByPlayerCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

/**
 * S3 (owner list 2026-12-08): Everlasting Beef and Eternal Steak from Artifacts – food that is never used up. Values
 * from Artifacts' ItemConfigs/ModItems: raw and cooked beef food values, 15 s cooldown after eating, not stackable,
 * no durability (Artifacts' default). Found like in Artifacts: 1/500 when a player kills a cow or mooshroom (cooked if
 * the animal burns), butcher chests in villages (5 %) and the general accessory chest pools. Cooking the beef gives
 * the steak (recipes in data).
 */
public final class EverlastingFoods {
    public static final float COOLDOWN_SECONDS = 15;
    public static final float BUTCHER_CHANCE = 0.05F;
    public static final float ANIMAL_CHANCE = 1 / 500F;
    static final List<ResourceKey<LootTable>> ANIMALS = List.of(vanilla("entities/cow"), vanilla("entities/mooshroom"));
    static final ResourceKey<LootTable> BUTCHER = vanilla("chests/village/village_butcher");

    public static Item everlastingBeef;
    public static Item eternalSteak;

    private EverlastingFoods() {
    }

    private static ResourceKey<LootTable> vanilla(String path) {
        return ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace(path));
    }

    static void register() {
        everlastingBeef = item("everlasting_beef", new Item.Properties().food(Foods.BEEF));
        eternalSteak = item("eternal_steak", new Item.Properties().food(Foods.COOKED_BEEF));
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (source == LootTableSource.REPLACED) {
                return;
            }
            if (ANIMALS.contains(key)) {
                tableBuilder.withPool(animalPool());
            } else if (key.equals(BUTCHER)) {
                tableBuilder.withPool(LootPool.lootPool()
                        .when(LootItemRandomChanceCondition.randomChance(BUTCHER_CHANCE))
                        .add(LootItem.lootTableItem(everlastingBeef)));
            }
        });
    }

    /** Like Artifacts' inject/entities/cow: 1/500 on a player kill, cooked like vanilla beef if the animal burns. */
    public static LootPool.Builder animalPool() {
        return LootPool.lootPool()
                .when(LootItemRandomChanceCondition.randomChance(ANIMAL_CHANCE))
                .when(LootItemKilledByPlayerCondition.killedByPlayer())
                .add(LootItem.lootTableItem(everlastingBeef)
                        .apply(SmeltItemFunction.smelted().when(LootItemEntityPropertyCondition.hasProperties(
                                LootContext.EntityTarget.THIS, EntityPredicate.Builder.entity()
                                        .flags(EntityFlagsPredicate.Builder.flags().setOnFire(true))))));
    }

    private static Item item(String name, Item.Properties properties) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, TrueAccessories.id(name));
        return Registry.register(BuiltInRegistries.ITEM, key,
                new EverlastingFoodItem(properties.stacksTo(1).useCooldown(COOLDOWN_SECONDS).setId(key)));
    }

    public static boolean isEverlasting(ItemStack stack) {
        return stack.is(everlastingBeef) || stack.is(eternalSteak);
    }

    /**
     * Eats a copy, so hunger, saturation, sounds, statistics and advancements work as for normal beef while the held
     * stack stays. Artifacts does the same with a mixin on Consumable.onConsume; overriding the item avoids the mixin.
     */
    static final class EverlastingFoodItem extends Item {
        EverlastingFoodItem(Properties properties) {
            super(properties);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
            super.finishUsingItem(stack.copy(), level, entity);
            return stack;
        }
    }
}
