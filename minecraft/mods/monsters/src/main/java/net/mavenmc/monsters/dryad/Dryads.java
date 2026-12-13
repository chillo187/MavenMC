package net.mavenmc.monsters.dryad;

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

/** Registration of the Dryad (working name): entity type, attributes and spawn egg. */
public final class Dryads {
    public static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE, TrueMonsters.id("dryad"));
    /** Hitbox and eye height of the vanilla skeleton: the dryad is as tall (2 blocks with its petal hair). */
    public static final EntityType<Dryad> DRYAD = EntityType.Builder
            .<Dryad>of(Dryad::new, MobCategory.MONSTER)
            .sized(0.6F, 1.99F)
            .eyeHeight(1.74F)
            .clientTrackingRange(8)
            .build(KEY);

    public static Item spawnEgg;

    private Dryads() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY, DRYAD);
        FabricDefaultAttributeRegistry.register(DRYAD, Dryad.createAttributes());
        ResourceKey<Item> eggKey = ResourceKey.create(Registries.ITEM, TrueMonsters.id("dryad_spawn_egg"));
        spawnEgg = Registry.register(BuiltInRegistries.ITEM, eggKey,
                new SpawnEggItem(new Item.Properties().spawnEgg(DRYAD).setId(eggKey)));
    }
}
