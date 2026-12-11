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
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;

/**
 * Lying nether portals (TP3b): one own portal block and its point-of-interest type, registered only when the setting
 * is on at start-up. An extra block means every client needs True Portals, so with the setting off nothing is
 * registered and vanilla clients can still join (Smart Return and fixed links stay server-only).
 *
 * <p>Automated tests switch it on with the system property {@code true_portals.lyingPortals=true}.
 */
public final class LyingPortals {
    public static final ResourceKey<Block> BLOCK_KEY = ResourceKey.create(Registries.BLOCK, TruePortals.id("lying_nether_portal"));
    public static final ResourceKey<PoiType> POI_KEY = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, TruePortals.id("lying_nether_portal"));

    private static Block block;

    private LyingPortals() {
    }

    /** Registers the block and its point-of-interest type if lying portals are switched on. Call once at start-up. */
    public static void register() {
        if (!TruePortals.config().lyingPortals() && !Boolean.getBoolean("true_portals.lyingPortals")) {
            return;
        }
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
                .setId(BLOCK_KEY)
                .noCollision()
                .noOcclusion()
                .strength(-1.0F)
                .sound(SoundType.GLASS)
                .lightLevel(state -> 11)
                .pushReaction(PushReaction.BLOCK)
                .noLootTable();
        block = Registry.register(BuiltInRegistries.BLOCK, BLOCK_KEY, new LyingPortalBlock(properties));
        // Same values as vanilla's nether portal point of interest (no tickets, valid range 1).
        Registry.register(BuiltInRegistries.POINT_OF_INTEREST_TYPE, POI_KEY,
                new PoiType(Set.copyOf(block.getStateDefinition().getPossibleStates()), 0, 1));
        TruePortals.LOGGER.info("[{}] Lying portals registered.", TruePortals.MOD_ID);
    }

    /** Whether lying portals exist in this game. */
    public static boolean enabled() {
        return block != null;
    }

    /** The lying portal block, or {@code null} if lying portals are off. */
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
