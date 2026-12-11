package net.mavenmc.portals.shape;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.mavenmc.portals.TruePortals;
import net.mavenmc.portals.config.PortalsConfig;
import net.mavenmc.portals.lying.LyingPortals;
import net.mavenmc.portals.shape.FrameShape.Axis;
import net.mavenmc.portals.shape.FrameShape.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Free portal shapes (TP3) in the game: lighting fire inside a closed frame of any form opens a nether portal, and a lit
 * portal of any form stays open when a neighbour changes as long as its frame is still closed.
 */
public final class FreeShapes {
    /** Place portal blocks without neighbour updates, like vanilla does when it opens a portal. */
    private static final int PLACE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** From the fire, a frame block must be this close straight along each direction of the plane (quick check). */
    public static final int MAX_REACH = 64;

    private static String cachedFrameText;
    private static Set<Block> cachedFrames = Set.of(Blocks.OBSIDIAN);

    private FreeShapes() {
    }

    /**
     * Called when fire is placed: if free shapes are on and the fire sits inside a closed frame, fills the frame with
     * portal blocks. Returns whether a portal was opened (then the fire is replaced and vanilla does nothing more).
     */
    public static boolean tryOpen(Level level, BlockPos firePos) {
        PortalsConfig config = TruePortals.config();
        boolean upright = config.freeShapes();
        boolean lying = LyingPortals.enabled();
        if (!(upright || lying) || !(level.dimension() == Level.OVERWORLD || level.dimension() == Level.NETHER)) {
            return false;
        }
        return open(level, firePos, config.maxPortalSize(), upright, lying);
    }

    /** Opens an upright portal in the closed frame around {@code pos} (x plane first, like vanilla); returns whether it worked. */
    public static boolean open(LevelAccessor level, BlockPos pos, int maxBlocks) {
        return open(level, pos, maxBlocks, true, false);
    }

    /**
     * Opens a portal in the closed frame around {@code pos}: upright planes first (x, then z, like vanilla), then the
     * lying plane. Returns whether it worked.
     */
    public static boolean open(LevelAccessor level, BlockPos pos, int maxBlocks, boolean upright, boolean lying) {
        Set<Block> frames = frameBlocks();
        FrameShape.Classifier classifier = (x, y, z) -> {
            BlockState state = level.getBlockState(new BlockPos(x, y, z));
            if (frames.contains(state.getBlock())) {
                return Kind.FRAME;
            }
            return state.isAir() || state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE) ? Kind.INSIDE : Kind.OTHER;
        };
        for (Axis axis : Axis.values()) {
            boolean allowed = axis == Axis.Y ? lying && LyingPortals.enabled() : upright;
            if (!allowed) {
                continue;
            }
            if (!FrameShape.framedInAllDirections(classifier, pos.getX(), pos.getY(), pos.getZ(), axis, MAX_REACH)) {
                continue;
            }
            Optional<LongOpenHashSet> inside = FrameShape.detect(classifier, pos.getX(), pos.getY(), pos.getZ(), axis, maxBlocks);
            if (inside.isPresent()) {
                BlockState portal = axis == Axis.Y
                        ? LyingPortals.block().defaultBlockState()
                        : Blocks.NETHER_PORTAL.defaultBlockState().setValue(NetherPortalBlock.AXIS, vanilla(axis));
                inside.get().forEach(packed -> level.setBlock(BlockPos.of(packed), portal, PLACE_FLAGS));
                return true;
            }
        }
        return false;
    }

    /**
     * Whether the lit portal containing {@code pos} still has a closed frame. Used when vanilla's rectangle check would
     * close a portal after a neighbour change; only consulted while free shapes are on.
     */
    public static boolean stillClosed(BlockGetter level, BlockPos pos, BlockState portalState) {
        PortalsConfig config = TruePortals.config();
        return config.freeShapes() && closedFrame(level, pos, portalState, config.maxPortalSize());
    }

    /** Whether the portal of {@code portalState} blocks around {@code pos} is enclosed by frame blocks. */
    public static boolean closedFrame(BlockGetter level, BlockPos pos, BlockState portalState, int maxBlocks) {
        Set<Block> frames = frameBlocks();
        Axis axis = portalState.getValue(NetherPortalBlock.AXIS) == Direction.Axis.Z ? Axis.Z : Axis.X;
        FrameShape.Classifier classifier = (x, y, z) -> {
            BlockState state = level.getBlockState(new BlockPos(x, y, z));
            if (state.equals(portalState)) {
                return Kind.INSIDE;
            }
            return frames.contains(state.getBlock()) ? Kind.FRAME : Kind.OTHER;
        };
        return FrameShape.detect(classifier, pos.getX(), pos.getY(), pos.getZ(), axis, maxBlocks).isPresent();
    }

    /** Whether the lying portal around {@code pos} is still enclosed by frame blocks in its floor plane. */
    public static boolean closedLying(BlockGetter level, BlockPos pos, BlockState portalState) {
        Set<Block> frames = frameBlocks();
        FrameShape.Classifier classifier = (x, y, z) -> {
            BlockState state = level.getBlockState(new BlockPos(x, y, z));
            if (state.equals(portalState)) {
                return Kind.INSIDE;
            }
            return frames.contains(state.getBlock()) ? Kind.FRAME : Kind.OTHER;
        };
        return FrameShape.detect(classifier, pos.getX(), pos.getY(), pos.getZ(), Axis.Y, TruePortals.config().maxPortalSize()).isPresent();
    }

    /** The frame blocks from the settings (parsed once per change of the text). Unknown ids are ignored; none means obsidian. */
    public static synchronized Set<Block> frameBlocks() {
        String text = TruePortals.config().frameBlocks();
        if (!text.equals(cachedFrameText)) {
            cachedFrames = parseFrames(text);
            cachedFrameText = text;
        }
        return cachedFrames;
    }

    static Set<Block> parseFrames(String text) {
        Set<Block> blocks = new HashSet<>();
        for (String part : text.split(",")) {
            if (part.isBlank()) {
                continue;
            }
            try {
                Block block = BuiltInRegistries.BLOCK.getValue(Identifier.parse(part.trim()));
                if (block != Blocks.AIR) {
                    blocks.add(block);
                }
            } catch (RuntimeException invalidId) {
                // Not a valid id: ignored, as the tooltip says.
            }
        }
        return blocks.isEmpty() ? Set.of(Blocks.OBSIDIAN) : Set.copyOf(blocks);
    }

    private static Direction.Axis vanilla(Axis axis) {
        return axis == Axis.Z ? Direction.Axis.Z : Direction.Axis.X;
    }
}
