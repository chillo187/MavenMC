package net.mavenmc.monsters.magmamonitor;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.mavenmc.monsters.TrueMonsters;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

/** Registration of the Magma Monitor: entity type, attributes, spawn egg and the fire breath damage type. */
public final class MagmaMonitors {
    public static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE,
            TrueMonsters.id("magma_monitor"));
    /**
     * Hitbox 1.5 x 1.3 blocks: covers the body between the splayed legs (24 px wide); head and tail reach out of it
     * like the camel's and the sniffer's. Immune to fire and lava (concept: lives in lava caves and the Nether).
     */
    public static final EntityType<MagmaMonitor> MAGMA_MONITOR = EntityType.Builder
            .<MagmaMonitor>of(MagmaMonitor::new, MobCategory.MONSTER)
            .sized(1.5F, 1.3F)
            .eyeHeight(0.85F)
            .fireImmune()
            .clientTrackingRange(10)
            .build(KEY);
    /** Data-driven damage type (data/true_monsters/damage_type/fire_breath.json, tagged is_fire and no_knockback). */
    public static final ResourceKey<DamageType> FIRE_BREATH = ResourceKey.create(Registries.DAMAGE_TYPE,
            TrueMonsters.id("fire_breath"));

    public static Item spawnEgg;

    private MagmaMonitors() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY, MAGMA_MONITOR);
        FabricDefaultAttributeRegistry.register(MAGMA_MONITOR, MagmaMonitor.createAttributes());
        ResourceKey<Item> eggKey = ResourceKey.create(Registries.ITEM, TrueMonsters.id("magma_monitor_spawn_egg"));
        spawnEgg = Registry.register(BuiltInRegistries.ITEM, eggKey,
                new SpawnEggItem(new Item.Properties().spawnEgg(MAGMA_MONITOR).setId(eggKey)));
    }
}
