package net.mavenmc.monsters.nagaqueen;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.mavenmc.monsters.TrueMonsters;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

/** Registration of the Naga Queen (boss) and her body segments: entity types, attributes and spawn egg. */
public final class NagaQueens {
    public static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE,
            TrueMonsters.id("naga_queen"));
    public static final ResourceKey<EntityType<?>> SEGMENT_KEY = ResourceKey.create(Registries.ENTITY_TYPE,
            TrueMonsters.id("naga_segment"));
    /** Hitbox 2 x 3.5 blocks: her raised head and fore-body with the hood. */
    public static final EntityType<NagaQueen> NAGA_QUEEN = EntityType.Builder
            .<NagaQueen>of(NagaQueen::new, MobCategory.MONSTER)
            .sized(2.0F, 3.5F)
            .eyeHeight(3.0F)
            .clientTrackingRange(12)
            .build(KEY);
    /** One body segment: about 0.9 blocks thick, drawn twice the model's size. */
    public static final EntityType<NagaSegment> NAGA_SEGMENT = EntityType.Builder
            .<NagaSegment>of(NagaSegment::new, MobCategory.MISC)
            .sized(1.0F, 0.9F)
            .clientTrackingRange(12)
            .updateInterval(1)
            .noLootTable()
            .build(SEGMENT_KEY);

    public static Item spawnEgg;

    private NagaQueens() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY, NAGA_QUEEN);
        Registry.register(BuiltInRegistries.ENTITY_TYPE, SEGMENT_KEY, NAGA_SEGMENT);
        FabricDefaultAttributeRegistry.register(NAGA_QUEEN, NagaQueen.createAttributes());
        FabricDefaultAttributeRegistry.register(NAGA_SEGMENT, Mob.createMobAttributes());
        ResourceKey<Item> eggKey = ResourceKey.create(Registries.ITEM, TrueMonsters.id("naga_queen_spawn_egg"));
        spawnEgg = Registry.register(BuiltInRegistries.ITEM, eggKey,
                new SpawnEggItem(new Item.Properties().spawnEgg(NAGA_QUEEN).setId(eggKey)));
    }
}
