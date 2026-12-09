package net.mavenmc.accessories;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableSource;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

/**
 * A3 – accessories are found in chests of vanilla structures (owner decision Q15). One extra pool per chest with a
 * single roll behind a chance condition, so a chest holds at most one accessory. Vanilla tables stay untouched apart
 * from the added pool; tables another mod replaced completely are left alone.
 */
public final class AccessoryLoot {
    /** Simple pieces: leather, iron, copper, gold and other common materials. */
    public static final Set<Accessory> SIMPLE = EnumSet.of(
            Accessory.AMETHYST_RING, Accessory.REDSTONE_RING, Accessory.LAPIS_RING,
            Accessory.PANIC_NECKLACE, Accessory.IRON_SHIELD_NECKLACE,
            Accessory.GOLDEN_CIRCLET, Accessory.ANGLERS_HAT,
            Accessory.MINERS_GOGGLES, Accessory.COPPER_MONOCLE,
            Accessory.LEATHER_BELT, Accessory.RABBIT_HIDE_BELT, Accessory.GOLDEN_BELT, Accessory.IRON_BELT,
            Accessory.LEATHER_GLOVES, Accessory.IRON_GAUNTLETS, Accessory.DIGGING_CLAWS,
            Accessory.RABBIT_FOOT_SHOES, Accessory.RUNNING_SHOES,
            // S2: the milder Artifacts pieces; the stronger ones are valuable (owner decision 2026-12-08)
            Accessory.NOVELTY_DRINKING_HAT, Accessory.PLASTIC_DRINKING_HAT, Accessory.COWBOY_HAT, Accessory.GOLDEN_HOOK,
            Accessory.KITTY_SLIPPERS, Accessory.ROOTED_BOOTS,
            // S5: snowshoes are mild; fangs, lucky charm and crystal heart are valuable
            Accessory.SNOWSHOES);
    /** Valuable pieces: diamond, emerald, netherite, blaze, prismarine and the rarer specials. */
    public static final Set<Accessory> VALUABLE = EnumSet.complementOf(EnumSet.copyOf(SIMPLE));

    /** Chance that a chest of the tier holds an accessory (spec: 5–15 %). */
    public static final float SIMPLE_CHANCE = 0.10F;
    public static final float VALUABLE_CHANCE = 0.12F;

    public static final List<ResourceKey<LootTable>> SIMPLE_CHESTS = chests(
            "abandoned_mineshaft", "simple_dungeon", "desert_pyramid", "jungle_temple",
            "shipwreck_supply", "shipwreck_treasure",
            "village/village_weaponsmith", "village/village_armorer", "village/village_toolsmith",
            "village/village_temple", "village/village_tannery");
    public static final List<ResourceKey<LootTable>> VALUABLE_CHESTS = chests(
            "stronghold_corridor", "stronghold_crossing", "stronghold_library", "ancient_city",
            "bastion_treasure", "bastion_other", "bastion_bridge", "bastion_hoglin_stable",
            "end_city_treasure", "underwater_ruin_big", "underwater_ruin_small");

    private static final Map<ResourceKey<LootTable>, Boolean> VALUABLE_BY_CHEST = Stream.concat(
                    SIMPLE_CHESTS.stream().map(key -> Map.entry(key, false)),
                    VALUABLE_CHESTS.stream().map(key -> Map.entry(key, true)))
            .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));

    private AccessoryLoot() {
    }

    private static List<ResourceKey<LootTable>> chests(String... names) {
        return Stream.of(names)
                .map(name -> ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace("chests/" + name)))
                .toList();
    }

    static void register() {
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            Boolean valuable = VALUABLE_BY_CHEST.get(key);
            // Not only isBuiltin(): in 26.3 the vanilla chest tables arrive with source DATA_PACK (seen in CI). Tables a
            // mod replaced completely (REPLACED) are left alone.
            if (valuable != null && source != LootTableSource.REPLACED) {
                tableBuilder.withPool(pool(valuable));
            }
        });
    }

    /** One roll from every accessory and the everlasting beef (S4: Mimic drop and campsite chests). */
    public static LootPool.Builder allAccessoriesPool() {
        LootPool.Builder pool = LootPool.lootPool();
        for (Accessory accessory : Accessory.values()) {
            pool.add(LootItem.lootTableItem(AccessoryItems.get(accessory)));
        }
        return pool.add(LootItem.lootTableItem(EverlastingFoods.everlastingBeef));
    }

    private static LootPool.Builder pool(boolean valuable) {
        // One roll (the pool default) behind a chance condition: at most one accessory per chest.
        LootPool.Builder pool = LootPool.lootPool()
                .when(LootItemRandomChanceCondition.randomChance(valuable ? VALUABLE_CHANCE : SIMPLE_CHANCE));
        for (Accessory accessory : valuable ? VALUABLE : SIMPLE) {
            pool.add(LootItem.lootTableItem(AccessoryItems.get(accessory)));
        }
        // S3: Everlasting Beef is part of Artifacts' general artifact table, so it joins both tiers as one entry.
        pool.add(LootItem.lootTableItem(EverlastingFoods.everlastingBeef));
        return pool;
    }
}
