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

/** Registers the placed backpacks (one block per design, same ids as the items) and their block entity type. */
public final class BackpackBlocks {
    private static final Map<BackpackDesign, BackpackBlock> BLOCKS = new EnumMap<>(BackpackDesign.class);
    public static BlockEntityType<BackpackBlockEntity> BLOCK_ENTITY;

    private BackpackBlocks() {
    }

    static void register() {
        for (BackpackDesign design : BackpackDesign.values()) {
            ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, TrueBackpacks.id(design.itemId()));
            BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
                    .setId(key)
                    .strength(0.3F)
                    .sound(soundOf(design))
                    .noOcclusion()
                    .noLootTable();
            BLOCKS.put(design, Registry.register(BuiltInRegistries.BLOCK, key, new BackpackBlock(design, properties)));
        }
        BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, TrueBackpacks.id("backpack"),
                new BlockEntityType<>(BackpackBlockEntity::new, Set.<Block>copyOf(BLOCKS.values())));
    }

    private static SoundType soundOf(BackpackDesign design) {
        return switch (design) {
            case BAMBOO -> SoundType.BAMBOO_WOOD;
            case CARDBOARD_BOX -> SoundType.SCAFFOLDING;
            case MINI_CHEST, WANDERING_BAG -> SoundType.WOOD;
            case TRASH_CAN, ROCKET -> SoundType.METAL;
            case HONEY_JAR, END_CRYSTAL -> SoundType.GLASS;
            case TURTLE_SHELL -> SoundType.BONE_BLOCK;
            case NETHERITE -> SoundType.NETHERITE_BLOCK;
            default -> SoundType.WOOL;
        };
    }

    public static BackpackBlock get(BackpackDesign design) {
        return BLOCKS.get(design);
    }

    public static Collection<BackpackBlock> all() {
        return Collections.unmodifiableCollection(BLOCKS.values());
    }
}
