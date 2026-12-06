package net.mavenmc.accessories;

import java.util.List;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.material.MapColor;

/**
 * The ruby (owner decisions Q21–Q23, 2026-12-06): gem, ruby block, ruby ore and deepslate ruby ore that work exactly
 * like emerald – same block properties, the same biomes (mountains), heights and vein size, one gem per ore with
 * Fortune, Silk Touch keeps the ore, iron pickaxe or better. No recipes yet (owner decision Q23).
 */
public final class RubyBlocks {
    /** Biomes that generate emerald ore in 26.3 (read from the vanilla biome files). */
    static final List<ResourceKey<Biome>> EMERALD_BIOMES = List.of(Biomes.WINDSWEPT_FOREST,
            Biomes.WINDSWEPT_GRAVELLY_HILLS, Biomes.WINDSWEPT_HILLS, Biomes.MEADOW, Biomes.GROVE, Biomes.FROZEN_PEAKS,
            Biomes.STONY_PEAKS, Biomes.SNOWY_SLOPES, Biomes.JAGGED_PEAKS, Biomes.CHERRY_GROVE);
    public static final ResourceKey<PlacedFeature> ORE_RUBY =
            ResourceKey.create(Registries.PLACED_FEATURE, TrueAccessories.id("ore_ruby"));

    public static Item ruby;
    public static Block rubyBlock;
    public static Block rubyOre;
    public static Block deepslateRubyOre;

    private RubyBlocks() {
    }

    static void register() {
        ruby = item("ruby", new Item.Properties());
        rubyBlock = block("ruby_block", properties -> new Block(properties.mapColor(MapColor.FIRE)),
                Blocks.EMERALD_BLOCK);
        rubyOre = block("ruby_ore", properties -> new DropExperienceBlock(UniformInt.of(3, 7), properties),
                Blocks.EMERALD_ORE);
        deepslateRubyOre = block("deepslate_ruby_ore",
                properties -> new DropExperienceBlock(UniformInt.of(3, 7), properties), Blocks.DEEPSLATE_EMERALD_ORE);
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(EMERALD_BIOMES),
                GenerationStep.Decoration.UNDERGROUND_ORES, ORE_RUBY);
    }

    /** Ruby items in creative tab order. */
    public static List<Item> creativeTabItems() {
        return List.of(ruby, rubyBlock.asItem(), rubyOre.asItem(), deepslateRubyOre.asItem());
    }

    private static Item item(String path, Item.Properties properties) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, TrueAccessories.id(path));
        return Registry.register(BuiltInRegistries.ITEM, key, new Item(properties.setId(key)));
    }

    private static Block block(String path, java.util.function.Function<BlockBehaviour.Properties, Block> factory,
            Block copyOf) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, TrueAccessories.id(path));
        Block block = Registry.register(BuiltInRegistries.BLOCK, key,
                factory.apply(BlockBehaviour.Properties.ofFullCopy(copyOf).setId(key)));
        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, TrueAccessories.id(path));
        Registry.register(BuiltInRegistries.ITEM, itemKey,
                new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
        return block;
    }
}
