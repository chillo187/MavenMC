package net.mavenmc.monsters.blossommoth;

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

/** Registration of the Blossom Moth (working name): entity type, attributes and spawn egg. */
public final class BlossomMoths {
    public static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE,
            TrueMonsters.id("blossom_moth"));
    /**
     * Hitbox 0.8 x 0.6 blocks: body and head (the wings spread on to 1.3 blocks, like the bee's hitbox leaves out its
     * wings). Ambient like the bat: a creature of the meadows, not a monster.
     */
    public static final EntityType<BlossomMoth> BLOSSOM_MOTH = EntityType.Builder
            .<BlossomMoth>of(BlossomMoth::new, MobCategory.AMBIENT)
            .sized(0.8F, 0.6F)
            .eyeHeight(0.4F)
            .clientTrackingRange(8)
            .build(KEY);

    public static Item spawnEgg;

    private BlossomMoths() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY, BLOSSOM_MOTH);
        FabricDefaultAttributeRegistry.register(BLOSSOM_MOTH, BlossomMoth.createAttributes());
        ResourceKey<Item> eggKey = ResourceKey.create(Registries.ITEM, TrueMonsters.id("blossom_moth_spawn_egg"));
        spawnEgg = Registry.register(BuiltInRegistries.ITEM, eggKey,
                new SpawnEggItem(new Item.Properties().spawnEgg(BLOSSOM_MOTH).setId(eggKey)));
    }
}
