package net.mavenmc.monsters.flameghost;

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

/** Registration of the Flame Ghost: entity type, attributes and spawn egg. */
public final class FlameGhosts {
    public static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE,
            TrueMonsters.id("flame_ghost"));
    /**
     * Hitbox 0.7 x 2.2 blocks: from the ground to the top of the head (the model hovers 3 px above the ground, its
     * head ends at 36 px, the horns reach 39 px). Immune to fire and lava; takes no fall damage (entity type tag
     * minecraft:fall_damage_immune).
     */
    public static final EntityType<FlameGhost> FLAME_GHOST = EntityType.Builder
            .<FlameGhost>of(FlameGhost::new, MobCategory.MONSTER)
            .sized(0.7F, 2.2F)
            .eyeHeight(1.9F)
            .fireImmune()
            .clientTrackingRange(10)
            .build(KEY);

    public static Item spawnEgg;

    private FlameGhosts() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY, FLAME_GHOST);
        FabricDefaultAttributeRegistry.register(FLAME_GHOST, FlameGhost.createAttributes());
        ResourceKey<Item> eggKey = ResourceKey.create(Registries.ITEM, TrueMonsters.id("flame_ghost_spawn_egg"));
        spawnEgg = Registry.register(BuiltInRegistries.ITEM, eggKey,
                new SpawnEggItem(new Item.Properties().spawnEgg(FLAME_GHOST).setId(eggKey)));
    }
}
