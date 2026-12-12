package net.mavenmc.portals.shape;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Optional;
import net.mavenmc.portals.TruePortals;
import net.mavenmc.portals.config.PortalsConfig;
import net.mavenmc.portals.lying.LyingPortals;
import net.mavenmc.portals.shape.FrameShape.Axis;
import net.mavenmc.portals.shape.FrameShape.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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

    /** The only frame block in the game world (owner rule 2026-12-11); other frames come later through the editor. */
    public static final Block FRAME = Blocks.OBSIDIAN;

    private FreeShapes() {
    }

    /**
     * Called when fire is placed: if free shapes are on and the fire sits inside a closed frame, fills the frame with
     * portal blocks. Returns whether a portal was opened (then the fire is replaced and vanilla does nothing more).
     */
    public static boolean tryOpen(Level level, BlockPos firePos) {
        PortalsConfig config = TruePortals.config();
        boolean upright = config.freeShapes();
        boolean lying = config.lyingPortals();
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
        FrameShape.Classifier classifier = (x, y, z) -> {
            BlockState state = level.getBlockState(new BlockPos(x, y, z));
            if (state.is(FRAME)) {
                return Kind.FRAME;
            }
            return state.isAir() || state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE) ? Kind.INSIDE : Kind.OTHER;
        };
        for (Axis axis : Axis.values()) {
            boolean allowed = axis == Axis.Y ? lying : upright;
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
        return closedFrame(level, pos, portalState, maxBlocks, FRAME);
    }

    /** Like {@link #closedFrame(BlockGetter, BlockPos, BlockState, int)} with another frame block (editor, TP8d). */
    public static boolean closedFrame(BlockGetter level, BlockPos pos, BlockState portalState, int maxBlocks, Block frame) {
        Axis axis = portalState.getValue(NetherPortalBlock.AXIS) == Direction.Axis.Z ? Axis.Z : Axis.X;
        FrameShape.Classifier classifier = (x, y, z) -> {
            BlockState state = level.getBlockState(new BlockPos(x, y, z));
            if (state.equals(portalState)) {
                return Kind.INSIDE;
            }
            return state.is(frame) ? Kind.FRAME : Kind.OTHER;
        };
        return FrameShape.detect(classifier, pos.getX(), pos.getY(), pos.getZ(), axis, maxBlocks).isPresent();
    }

    /** Whether the lying portal around {@code pos} is still enclosed by frame blocks in its floor plane. */
    public static boolean closedLying(BlockGetter level, BlockPos pos, BlockState portalState) {
        return closedLying(level, pos, portalState, FRAME);
    }

    /** Like {@link #closedLying(BlockGetter, BlockPos, BlockState)} with another frame block (editor, TP8d). */
    public static boolean closedLying(BlockGetter level, BlockPos pos, BlockState portalState, Block frame) {
        FrameShape.Classifier classifier = (x, y, z) -> {
            BlockState state = level.getBlockState(new BlockPos(x, y, z));
            if (state.equals(portalState)) {
                return Kind.INSIDE;
            }
            return state.is(frame) ? Kind.FRAME : Kind.OTHER;
        };
        return FrameShape.detect(classifier, pos.getX(), pos.getY(), pos.getZ(), Axis.Y, TruePortals.config().maxPortalSize()).isPresent();
    }

    private static Direction.Axis vanilla(Axis axis) {
        return axis == Axis.Z ? Direction.Axis.Z : Direction.Axis.X;
    }
}
