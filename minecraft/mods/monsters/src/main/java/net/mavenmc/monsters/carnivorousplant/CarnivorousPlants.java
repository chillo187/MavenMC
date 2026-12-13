package net.mavenmc.monsters.carnivorousplant;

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

/** Registration of the Carnivorous Plant (working name): entity type, attributes and spawn egg. */
public final class CarnivorousPlants {
    public static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE,
            TrueMonsters.id("carnivorous_plant"));
    /** Hitbox 0.9 x 1.9 blocks: the flower head (16 px wide) up to the petals on top. */
    public static final EntityType<CarnivorousPlant> CARNIVOROUS_PLANT = EntityType.Builder
            .<CarnivorousPlant>of(CarnivorousPlant::new, MobCategory.MONSTER)
            .sized(0.9F, 1.9F)
            .eyeHeight(1.5F)
            .clientTrackingRange(8)
            .build(KEY);

    public static Item spawnEgg;

    private CarnivorousPlants() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY, CARNIVOROUS_PLANT);
        FabricDefaultAttributeRegistry.register(CARNIVOROUS_PLANT, CarnivorousPlant.createAttributes());
        ResourceKey<Item> eggKey = ResourceKey.create(Registries.ITEM, TrueMonsters.id("carnivorous_plant_spawn_egg"));
        spawnEgg = Registry.register(BuiltInRegistries.ITEM, eggKey,
                new SpawnEggItem(new Item.Properties().spawnEgg(CARNIVOROUS_PLANT).setId(eggKey)));
    }
}
