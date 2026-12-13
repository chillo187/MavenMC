package net.mavenmc.monsters.forestspider;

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

/** Registration of the Forest Spider (working name): entity type, its spider thread, attributes and spawn egg. */
public final class ForestSpiders {
    public static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE,
            TrueMonsters.id("forest_spider"));
    public static final ResourceKey<EntityType<?>> THREAD_KEY = ResourceKey.create(Registries.ENTITY_TYPE,
            TrueMonsters.id("spider_thread"));
    /** Hitbox 1.5 x 1.0 blocks: a little bigger than the vanilla spider's (1.4 x 0.9) for the bigger abdomen. */
    public static final EntityType<ForestSpider> FOREST_SPIDER = EntityType.Builder
            .<ForestSpider>of(ForestSpider::new, MobCategory.MONSTER)
            .sized(1.5F, 1.0F)
            .eyeHeight(0.65F)
            .clientTrackingRange(8)
            .build(KEY);
    /** The spider thread flies as the vanilla string item, like the snowball flies as its item. */
    public static final EntityType<SpiderThread> SPIDER_THREAD = EntityType.Builder
            .<SpiderThread>of(SpiderThread::new, MobCategory.MISC)
            .sized(0.25F, 0.25F)
            .clientTrackingRange(4)
            .updateInterval(10)
            .noLootTable()
            .build(THREAD_KEY);

    public static Item spawnEgg;

    private ForestSpiders() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY, FOREST_SPIDER);
        Registry.register(BuiltInRegistries.ENTITY_TYPE, THREAD_KEY, SPIDER_THREAD);
        FabricDefaultAttributeRegistry.register(FOREST_SPIDER, ForestSpider.createAttributes());
        ResourceKey<Item> eggKey = ResourceKey.create(Registries.ITEM, TrueMonsters.id("forest_spider_spawn_egg"));
        spawnEgg = Registry.register(BuiltInRegistries.ITEM, eggKey,
                new SpawnEggItem(new Item.Properties().spawnEgg(FOREST_SPIDER).setId(eggKey)));
    }
}
