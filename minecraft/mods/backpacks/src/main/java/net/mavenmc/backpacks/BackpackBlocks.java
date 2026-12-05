package net.mavenmc.backpacks;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/** Registers the placed backpacks (one block per tier, same ids as the items) and their block entity type. */
public final class BackpackBlocks {
    private static final Map<BackpackTier, BackpackBlock> BLOCKS = new EnumMap<>(BackpackTier.class);
    public static BlockEntityType<BackpackBlockEntity> BLOCK_ENTITY;

    private BackpackBlocks() {
    }

    static void register() {
        for (BackpackTier tier : BackpackTier.values()) {
            ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, TrueBackpacks.id(tier.itemId()));
            BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
                    .setId(key)
                    .strength(0.3F)
                    .sound(soundOf(tier))
                    .noOcclusion()
                    .noLootTable()
                    .pushReaction(PushReaction.DESTROY);
            BLOCKS.put(tier, Registry.register(BuiltInRegistries.BLOCK, key, new BackpackBlock(tier, properties)));
        }
        BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, TrueBackpacks.id("backpack"),
                new BlockEntityType<>(BackpackBlockEntity::new, Set.<Block>copyOf(BLOCKS.values())));
    }

    private static SoundType soundOf(BackpackTier tier) {
        return switch (tier) {
            case BAMBOO -> SoundType.BAMBOO_WOOD;
            case NETHERITE -> SoundType.NETHERITE_BLOCK;
            default -> SoundType.WOOL;
        };
    }

    public static BackpackBlock get(BackpackTier tier) {
        return BLOCKS.get(tier);
    }

    public static Collection<BackpackBlock> all() {
        return Collections.unmodifiableCollection(BLOCKS.values());
    }
}
