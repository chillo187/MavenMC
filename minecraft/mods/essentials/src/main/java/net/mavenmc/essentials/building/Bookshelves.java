package net.mavenmc.essentials.building;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.mavenmc.essentials.TrueEssentials;
import net.mavenmc.essentials.mixin.BlockEntityTypeAccessor;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Bookshelves and chiseled bookshelves of every wood (package B5): like the vanilla blocks (enchanting power and three
 * books as drop for the bookshelf; slots, comparator and silk-touch drop for the chiseled one, which uses vanilla's block
 * entity), with the planks of their wood as frame and vanilla's books. Data in {@code data/true_essentials} (recipes, loot
 * tables) and vanilla's tags; the vanilla recipes are limited to oak.
 */
public final class Bookshelves {
    private static final List<Block> BLOCKS = new ArrayList<>();
    private static final List<Block> CHISELED = new ArrayList<>();

    private Bookshelves() {
    }

    public static void register() {
        register("spruce", Blocks.SPRUCE_PLANKS, true);
        register("birch", Blocks.BIRCH_PLANKS, true);
        register("jungle", Blocks.JUNGLE_PLANKS, true);
        register("acacia", Blocks.ACACIA_PLANKS, true);
        register("dark_oak", Blocks.DARK_OAK_PLANKS, true);
        register("mangrove", Blocks.MANGROVE_PLANKS, true);
        register("cherry", Blocks.CHERRY_PLANKS, true);
        register("pale_oak", Blocks.PALE_OAK_PLANKS, true);
        register("bamboo", Blocks.BAMBOO_PLANKS, true);
        register("crimson", Blocks.CRIMSON_PLANKS, false);
        register("warped", Blocks.WARPED_PLANKS, false);
        BlockEntityType<?> chiseledType = BuiltInRegistries.BLOCK_ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("chiseled_bookshelf"));
        BlockEntityTypeAccessor accessor = (BlockEntityTypeAccessor) chiseledType;
        Set<Block> valid = new HashSet<>(accessor.trueEssentials$validBlocks());
        valid.addAll(CHISELED);
        accessor.trueEssentials$setValidBlocks(Set.copyOf(valid));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> {
            output.insertAfter(Items.BOOKSHELF, BLOCKS.toArray(new Block[0]));
            output.insertAfter(Items.CHISELED_BOOKSHELF, CHISELED.toArray(new Block[0]));
        });
    }

    private static void register(String wood, Block planks, boolean burns) {
        String name = wood + "_bookshelf";
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, TrueEssentials.id(name));
        // The planks give sound, map colour and whether lava sets it alight; strength as the vanilla bookshelf. A full copy
        // would also take the planks' loot table and name, so both are set to the shelf's own.
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.ofFullCopy(planks).strength(1.5F).setId(key)
                .overrideLootTable(Optional.of(ResourceKey.create(Registries.LOOT_TABLE, TrueEssentials.id("blocks/" + name))))
                .overrideDescription("block.true_essentials." + name);
        Block block = Registry.register(BuiltInRegistries.BLOCK, key, new Block(properties));
        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, TrueEssentials.id(name));
        Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(itemKey)));
        if (burns) {
            FlammableBlockRegistry.getDefaultInstance().add(block, 30, 20); // as the vanilla bookshelf
        }
        BLOCKS.add(block);
        CHISELED.add(registerChiseled(wood, planks, burns));
    }

    private static Block registerChiseled(String wood, Block planks, boolean burns) {
        String name = wood + "_chiseled_bookshelf";
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, TrueEssentials.id(name));
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.ofFullCopy(Blocks.CHISELED_BOOKSHELF).mapColor(planks.defaultMapColor())
                .sound(planks.defaultBlockState().getSoundType()).setId(key)
                .overrideLootTable(Optional.of(ResourceKey.create(Registries.LOOT_TABLE, TrueEssentials.id("blocks/" + name))))
                .overrideDescription("block.true_essentials." + name);
        Block block = Registry.register(BuiltInRegistries.BLOCK, key, new ChiseledBookShelfBlock(properties));
        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, TrueEssentials.id(name));
        Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(itemKey)));
        if (burns) {
            FlammableBlockRegistry.getDefaultInstance().add(block, 30, 20); // as the vanilla chiseled bookshelf
        }
        return block;
    }

    public static List<Block> chiseled() {
        return Collections.unmodifiableList(CHISELED);
    }

    public static List<Block> all() {
        return Collections.unmodifiableList(BLOCKS);
    }
}
