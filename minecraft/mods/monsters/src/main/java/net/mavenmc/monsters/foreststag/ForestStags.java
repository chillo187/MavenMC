package net.mavenmc.monsters.foreststag;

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

/** Registration of the Forest Stag (working name): entity type, attributes and spawn egg. */
public final class ForestStags {
    public static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE,
            TrueMonsters.id("forest_stag"));
    /**
     * Hitbox 1.1 x 1.6 blocks: body and neck up to the top of the head (the antlers reach on to 2 blocks, like the
     * camel's hitbox leaves out its head). A neutral animal of the meadows: creature category like the cow.
     */
    public static final EntityType<ForestStag> FOREST_STAG = EntityType.Builder
            .<ForestStag>of(ForestStag::new, MobCategory.CREATURE)
            .sized(1.1F, 1.6F)
            .eyeHeight(1.4F)
            .clientTrackingRange(10)
            .build(KEY);

    public static Item spawnEgg;

    private ForestStags() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY, FOREST_STAG);
        FabricDefaultAttributeRegistry.register(FOREST_STAG, ForestStag.createAttributes());
        ResourceKey<Item> eggKey = ResourceKey.create(Registries.ITEM, TrueMonsters.id("forest_stag_spawn_egg"));
        spawnEgg = Registry.register(BuiltInRegistries.ITEM, eggKey,
                new SpawnEggItem(new Item.Properties().spawnEgg(FOREST_STAG).setId(eggKey)));
    }
}
