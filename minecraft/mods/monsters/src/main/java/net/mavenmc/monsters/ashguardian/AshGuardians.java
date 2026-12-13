package net.mavenmc.monsters.ashguardian;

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

/** Registration of the Ash Guardian: entity type, attributes and spawn egg. */
public final class AshGuardians {
    public static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE,
            TrueMonsters.id("ash_guardian"));
    /**
     * Hitbox 1.6 x 2.4 blocks: torso and head (the model's head ends at 34 px, the crystals reach 41 px); the arms
     * hang outside it like the iron golem's. Immune to fire and lava.
     */
    public static final EntityType<AshGuardian> ASH_GUARDIAN = EntityType.Builder
            .<AshGuardian>of(AshGuardian::new, MobCategory.MONSTER)
            .sized(1.6F, 2.4F)
            .eyeHeight(1.8F)
            .fireImmune()
            .clientTrackingRange(10)
            .build(KEY);

    public static Item spawnEgg;

    private AshGuardians() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY, ASH_GUARDIAN);
        FabricDefaultAttributeRegistry.register(ASH_GUARDIAN, AshGuardian.createAttributes());
        ResourceKey<Item> eggKey = ResourceKey.create(Registries.ITEM, TrueMonsters.id("ash_guardian_spawn_egg"));
        spawnEgg = Registry.register(BuiltInRegistries.ITEM, eggKey,
                new SpawnEggItem(new Item.Properties().spawnEgg(ASH_GUARDIAN).setId(eggKey)));
    }
}
