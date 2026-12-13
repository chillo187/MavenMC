package net.mavenmc.monsters.magmabeetle;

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

/** Registration of the Magma Beetle: entity type, attributes and spawn egg. */
public final class MagmaBeetles {
    public static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE,
            TrueMonsters.id("magma_beetle"));
    /**
     * Hitbox 0.95 x 0.95 blocks: the dome is 16 px wide and 17 px high, and the beetle fits through a gap of one
     * block. Immune to fire and lava.
     */
    public static final EntityType<MagmaBeetle> MAGMA_BEETLE = EntityType.Builder
            .<MagmaBeetle>of(MagmaBeetle::new, MobCategory.MONSTER)
            .sized(0.95F, 0.95F)
            .eyeHeight(0.4F)
            .fireImmune()
            .clientTrackingRange(8)
            .build(KEY);

    public static Item spawnEgg;

    private MagmaBeetles() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY, MAGMA_BEETLE);
        FabricDefaultAttributeRegistry.register(MAGMA_BEETLE, MagmaBeetle.createAttributes());
        ResourceKey<Item> eggKey = ResourceKey.create(Registries.ITEM, TrueMonsters.id("magma_beetle_spawn_egg"));
        spawnEgg = Registry.register(BuiltInRegistries.ITEM, eggKey,
                new SpawnEggItem(new Item.Properties().spawnEgg(MAGMA_BEETLE).setId(eggKey)));
    }
}
