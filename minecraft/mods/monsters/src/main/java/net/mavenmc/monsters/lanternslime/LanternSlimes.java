package net.mavenmc.monsters.lanternslime;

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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/** Registration of the Lantern Slime (working name): entity type, attributes, spawn egg and its light block. */
public final class LanternSlimes {
    public static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE,
            TrueMonsters.id("lantern_slime"));
    public static final ResourceKey<Block> LIGHT_KEY = ResourceKey.create(Registries.BLOCK,
            TrueMonsters.id("lantern_light"));
    /**
     * Hitbox 0.6 x 0.85 blocks: the shell (half a block) with its lobes and the base of the leaves. Ambient like the
     * bat: an atmospheric creature, not a monster.
     */
    public static final EntityType<LanternSlime> LANTERN_SLIME = EntityType.Builder
            .<LanternSlime>of(LanternSlime::new, MobCategory.AMBIENT)
            .sized(0.6F, 0.85F)
            .eyeHeight(0.5F)
            .clientTrackingRange(8)
            .build(KEY);

    public static Block lanternLight;
    public static Item spawnEgg;

    private LanternSlimes() {
    }

    public static void register() {
        lanternLight = Registry.register(BuiltInRegistries.BLOCK, LIGHT_KEY, new LanternLightBlock(
                BlockBehaviour.Properties.of()
                        .setId(LIGHT_KEY)
                        .replaceable()
                        .noCollision()
                        .noOcclusion()
                        .noLootTable()
                        .strength(-1.0F, 3600000.8F)
                        .pushReaction(PushReaction.DESTROY)
                        .lightLevel(state -> LanternLightBlock.LIGHT_LEVEL)));
        Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY, LANTERN_SLIME);
        FabricDefaultAttributeRegistry.register(LANTERN_SLIME, LanternSlime.createAttributes());
        ResourceKey<Item> eggKey = ResourceKey.create(Registries.ITEM, TrueMonsters.id("lantern_slime_spawn_egg"));
        spawnEgg = Registry.register(BuiltInRegistries.ITEM, eggKey,
                new SpawnEggItem(new Item.Properties().spawnEgg(LANTERN_SLIME).setId(eggKey)));
    }
}
