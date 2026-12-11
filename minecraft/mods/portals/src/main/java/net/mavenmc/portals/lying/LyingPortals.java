package net.mavenmc.portals.lying;

import java.util.Set;
import net.mavenmc.portals.TruePortals;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Lying nether portals (TP3b): the lying portal block (vanilla's nether portal turned flat, same properties) and its
 * point-of-interest type, so the portal search finds lying portals. Whether fire opens lying portals is the setting
 * "Lying portals".
 */
public final class LyingPortals {
    public static final ResourceKey<Block> BLOCK_KEY = ResourceKey.create(Registries.BLOCK, TruePortals.id("lying_nether_portal"));
    public static final ResourceKey<PoiType> POI_KEY = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, TruePortals.id("lying_nether_portal"));

    private static Block block;

    private LyingPortals() {
    }

    /** Registers the block and its point-of-interest type. Call once at start-up. */
    public static void register() {
        // 1:1 the properties of vanilla's nether portal (light, sound, no collision, unbreakable, random ticks).
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.ofFullCopy(Blocks.NETHER_PORTAL).setId(BLOCK_KEY);
        block = Registry.register(BuiltInRegistries.BLOCK, BLOCK_KEY, new LyingPortalBlock(properties));
        // Same values as vanilla's nether portal point of interest (no tickets, valid range 1).
        Registry.register(BuiltInRegistries.POINT_OF_INTEREST_TYPE, POI_KEY,
                new PoiType(Set.copyOf(block.getStateDefinition().getPossibleStates()), 0, 1));
    }

    /** The lying portal block. */
    public static Block block() {
        return block;
    }

    public static boolean is(BlockState state) {
        return block != null && state.is(block);
    }

    /** The holder of the point-of-interest type (for the lookup of lying portals). */
    public static Holder<PoiType> poiHolder() {
        return BuiltInRegistries.POINT_OF_INTEREST_TYPE.get(POI_KEY).orElseThrow();
    }
}
