package net.mavenmc.accessories.mimic;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.mavenmc.accessories.AccessoryLoot;
import net.mavenmc.accessories.TrueAccessories;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

/**
 * S4 (owner list 2026-12-08, "like Artifacts: campsites"): the Mimic and the underground campsites, registered like
 * in Artifacts (ModEntityTypes, ModSoundEvents, ModFeatures, ModFeaturesFabric). Placement as Artifacts' defaults:
 * 40 attempts per chunk, 1 in 10 kept, height -60 to 40, on a flat floor under a low ceiling (data
 * {@code worldgen/placed_feature/underground_campsite.json}), in every overworld biome.
 */
public final class MimicAndCampsites {
    public static final ResourceKey<EntityType<?>> MIMIC_KEY = ResourceKey.create(Registries.ENTITY_TYPE,
            TrueAccessories.id("mimic"));
    public static final EntityType<Mimic> MIMIC = EntityType.Builder.<Mimic>of(Mimic::new, MobCategory.MISC)
            .sized(14 / 16F, 14 / 16F)
            .clientTrackingRange(8)
            .build(MIMIC_KEY);
    public static final SoundEvent MIMIC_HURT = sound("entity.mimic.hurt");
    public static final SoundEvent MIMIC_DEATH = sound("entity.mimic.death");
    public static final SoundEvent MIMIC_OPEN = sound("entity.mimic.open");
    public static final SoundEvent MIMIC_CLOSE = sound("entity.mimic.close");
    public static final PlacementModifierType<CeilingHeightFilter> CEILING_HEIGHT_FILTER =
            placement("ceiling_height_filter", CeilingHeightFilter.CODEC);
    public static final PlacementModifierType<SurfaceFlatnessFilter> SURFACE_FLATNESS_FILTER =
            placement("surface_flatness_filter", SurfaceFlatnessFilter.CODEC);
    public static final ResourceKey<PlacedFeature> UNDERGROUND_CAMPSITE = ResourceKey.create(Registries.PLACED_FEATURE,
            TrueAccessories.id("underground_campsite"));
    public static final ResourceKey<LootTable> MIMIC_LOOT = ResourceKey.create(Registries.LOOT_TABLE,
            TrueAccessories.id("entities/mimic"));
    public static final ResourceKey<LootTable> CAMPSITE_CHEST = ResourceKey.create(Registries.LOOT_TABLE,
            TrueAccessories.id("chests/campsite_chest"));
    /** Artifacts' campsite chest: an artifact with 15 % (default_probability of its "artifact" pool). */
    public static final float CAMPSITE_CHEST_ACCESSORY_CHANCE = 0.15F;

    public static Item mimicSpawnEgg;

    private MimicAndCampsites() {
    }

    private static SoundEvent sound(String name) {
        return SoundEvent.createVariableRangeEvent(TrueAccessories.id(name));
    }

    private static <P extends net.minecraft.world.level.levelgen.placement.PlacementModifier> PlacementModifierType<P>
            placement(String name, MapCodec<P> codec) {
        return () -> codec;
    }

    public static void register() {
        Registry.register(BuiltInRegistries.ENTITY_TYPE, MIMIC_KEY, MIMIC);
        FabricDefaultAttributeRegistry.register(MIMIC, Mimic.createMobAttributes());
        for (SoundEvent sound : new SoundEvent[] {MIMIC_HURT, MIMIC_DEATH, MIMIC_OPEN, MIMIC_CLOSE}) {
            Registry.register(BuiltInRegistries.SOUND_EVENT, sound.location(), sound);
        }
        Registry.register(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE, TrueAccessories.id("ceiling_height_filter"),
                CEILING_HEIGHT_FILTER);
        Registry.register(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE, TrueAccessories.id("surface_flatness_filter"),
                SURFACE_FLATNESS_FILTER);
        Registry.register(BuiltInRegistries.FEATURE, TrueAccessories.id("campsite"), new CampsiteFeature());
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(),
                GenerationStep.Decoration.UNDERGROUND_STRUCTURES, UNDERGROUND_CAMPSITE);
        ResourceKey<Item> eggKey = ResourceKey.create(Registries.ITEM, TrueAccessories.id("mimic_spawn_egg"));
        mimicSpawnEgg = Registry.register(BuiltInRegistries.ITEM, eggKey,
                new SpawnEggItem(new Item.Properties().spawnEgg(MIMIC).setId(eggKey)));
        // The Mimic drops one accessory (Artifacts: one roll of its artifact table); the campsite chest holds one with
        // 15 %. Both from all accessories plus the everlasting beef, like Artifacts' general artifact table.
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (key.equals(MIMIC_LOOT)) {
                tableBuilder.withPool(AccessoryLoot.allAccessoriesPool());
            } else if (key.equals(CAMPSITE_CHEST)) {
                tableBuilder.withPool(AccessoryLoot.allAccessoriesPool()
                        .when(LootItemRandomChanceCondition.randomChance(CAMPSITE_CHEST_ACCESSORY_CHANCE)));
            }
        });
    }
}
