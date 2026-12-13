package net.mavenmc.monsters.rootbiter;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.mavenmc.monsters.TrueMonsters;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

/** Registration of the Root Biter (working name): entity type, attributes and spawn egg. */
public final class RootBiters {
    public static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE,
            TrueMonsters.id("root_biter"));
    /** Hitbox 0.9 x 0.8 blocks: the grass-block body is 14 px wide and its top 13 px above the ground. */
    public static final EntityType<RootBiter> ROOT_BITER = EntityType.Builder
            .<RootBiter>of(RootBiter::new, MobCategory.MONSTER)
            .sized(0.9F, 0.8F)
            .eyeHeight(0.55F)
            .clientTrackingRange(8)
            .build(KEY);

    public static Item spawnEgg;

    private RootBiters() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY, ROOT_BITER);
        FabricDefaultAttributeRegistry.register(ROOT_BITER, RootBiter.createAttributes());
        ResourceKey<Item> eggKey = ResourceKey.create(Registries.ITEM, TrueMonsters.id("root_biter_spawn_egg"));
        spawnEgg = Registry.register(BuiltInRegistries.ITEM, eggKey,
                new SpawnEggItem(new Item.Properties().spawnEgg(ROOT_BITER).setId(eggKey)));
    }
}
