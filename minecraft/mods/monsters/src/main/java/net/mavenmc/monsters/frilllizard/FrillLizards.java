package net.mavenmc.monsters.frilllizard;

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

/** Registration of the Frill Lizard (working name) and its spit: entity types, attributes and spawn egg. */
public final class FrillLizards {
    public static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE,
            TrueMonsters.id("frill_lizard"));
    public static final ResourceKey<EntityType<?>> SPIT_KEY = ResourceKey.create(Registries.ENTITY_TYPE,
            TrueMonsters.id("lizard_spit"));
    /**
     * Hitbox 1.3 x 1.3 blocks: the body with its sprawling legs up to its back (head, fan and tail reach beyond, like
     * the vanilla camel's neck). The rider sits on the saddle, 1.05 blocks up.
     */
    public static final EntityType<FrillLizard> FRILL_LIZARD = EntityType.Builder
            .<FrillLizard>of(FrillLizard::new, MobCategory.CREATURE)
            .sized(1.3F, 1.3F)
            .eyeHeight(1.25F)
            .passengerAttachments(1.05F)
            .clientTrackingRange(10)
            .build(KEY);
    public static final EntityType<LizardSpit> LIZARD_SPIT = EntityType.Builder
            .<LizardSpit>of(LizardSpit::new, MobCategory.MISC)
            .sized(0.25F, 0.25F)
            .clientTrackingRange(4)
            .updateInterval(10)
            .noLootTable()
            .build(SPIT_KEY);

    public static Item spawnEgg;

    private FrillLizards() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY, FRILL_LIZARD);
        Registry.register(BuiltInRegistries.ENTITY_TYPE, SPIT_KEY, LIZARD_SPIT);
        FabricDefaultAttributeRegistry.register(FRILL_LIZARD, FrillLizard.createAttributes());
        ResourceKey<Item> eggKey = ResourceKey.create(Registries.ITEM, TrueMonsters.id("frill_lizard_spawn_egg"));
        spawnEgg = Registry.register(BuiltInRegistries.ITEM, eggKey,
                new SpawnEggItem(new Item.Properties().spawnEgg(FRILL_LIZARD).setId(eggKey)));
    }
}
