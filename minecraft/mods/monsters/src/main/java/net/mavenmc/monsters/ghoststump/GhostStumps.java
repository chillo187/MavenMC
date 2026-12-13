package net.mavenmc.monsters.ghoststump;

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

/** Registration of the Ghost Stump (working name): entity type, attributes and spawn egg. */
public final class GhostStumps {
    public static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE,
            TrueMonsters.id("ghost_stump"));
    /** Hitbox 0.9 x 1.3 blocks: the trunk (12 px) with its moss cap, up to the top of the cap. */
    public static final EntityType<GhostStump> GHOST_STUMP = EntityType.Builder
            .<GhostStump>of(GhostStump::new, MobCategory.MONSTER)
            .sized(0.9F, 1.3F)
            .eyeHeight(0.8F)
            .clientTrackingRange(8)
            .build(KEY);

    public static Item spawnEgg;

    private GhostStumps() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY, GHOST_STUMP);
        FabricDefaultAttributeRegistry.register(GHOST_STUMP, GhostStump.createAttributes());
        ResourceKey<Item> eggKey = ResourceKey.create(Registries.ITEM, TrueMonsters.id("ghost_stump_spawn_egg"));
        spawnEgg = Registry.register(BuiltInRegistries.ITEM, eggKey,
                new SpawnEggItem(new Item.Properties().spawnEgg(GHOST_STUMP).setId(eggKey)));
    }
}
