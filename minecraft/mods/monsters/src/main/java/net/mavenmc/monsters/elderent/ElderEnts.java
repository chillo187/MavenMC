package net.mavenmc.monsters.elderent;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.mavenmc.monsters.TrueMonsters;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

/** Registration of the Elder Ent (boss) and its grasping roots: entity types, attributes and spawn egg. */
public final class ElderEnts {
    public static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE,
            TrueMonsters.id("elder_ent"));
    public static final ResourceKey<EntityType<?>> ROOTS_KEY = ResourceKey.create(Registries.ENTITY_TYPE,
            TrueMonsters.id("grasping_roots"));
    /** Hitbox 2.5 x 6 blocks: its trunk with the face up to the crown (roots and crown reach beyond). */
    public static final EntityType<ElderEnt> ELDER_ENT = EntityType.Builder
            .<ElderEnt>of(ElderEnt::new, MobCategory.MONSTER)
            .sized(2.5F, 6.0F)
            .eyeHeight(2.9F)
            .clientTrackingRange(12)
            .build(KEY);
    public static final EntityType<GraspingRoots> GRASPING_ROOTS = EntityType.Builder
            .<GraspingRoots>of(GraspingRoots::new, MobCategory.MISC)
            .sized(1.2F, 1.6F)
            .clientTrackingRange(10)
            .noLootTable()
            .build(ROOTS_KEY);

    public static Item spawnEgg;

    private ElderEnts() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY, ELDER_ENT);
        Registry.register(BuiltInRegistries.ENTITY_TYPE, ROOTS_KEY, GRASPING_ROOTS);
        FabricDefaultAttributeRegistry.register(ELDER_ENT, ElderEnt.createAttributes());
        FabricDefaultAttributeRegistry.register(GRASPING_ROOTS, Monster.createMonsterAttributes());
        ResourceKey<Item> eggKey = ResourceKey.create(Registries.ITEM, TrueMonsters.id("elder_ent_spawn_egg"));
        spawnEgg = Registry.register(BuiltInRegistries.ITEM, eggKey,
                new SpawnEggItem(new Item.Properties().spawnEgg(ELDER_ENT).setId(eggKey)));
    }
}
