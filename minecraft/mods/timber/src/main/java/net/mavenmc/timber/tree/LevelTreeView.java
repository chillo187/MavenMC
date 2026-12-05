package net.mavenmc.timber.tree;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * {@link TreeView} backed by the world (server or client side).
 *
 * <ul>
 *   <li>Logs: everything in {@code #minecraft:logs} (all vanilla trees incl. nether stems, and modded trees
 *       that use the tag); player-placed logs count as {@code OTHER} where known (server).</li>
 *   <li>Crown: natural leaves of {@code #minecraft:leaves} (vanilla leaves with {@code persistent=false}; modded
 *       leaves without that property count as natural), plus nether wart blocks and shroomlights for nether
 *       fungi.</li>
 * </ul>
 */
public final class LevelTreeView implements TreeView {
    private final BlockGetter level;
    private final Predicate<BlockPos> placedLog;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    /** @param placedLog tells whether a log was placed by a player (always {@code false} where unknown) */
    public LevelTreeView(BlockGetter level, Predicate<BlockPos> placedLog) {
        this.level = level;
        this.placedLog = placedLog;
    }

    /** Server-side view with placed-log protection as configured. */
    public static LevelTreeView server(ServerLevel level, boolean protectPlacedLogs) {
        return new LevelTreeView(level, protectPlacedLogs ? pos -> PlacedLogs.contains(level, pos) : pos -> false);
    }

    @Override
    public Kind kind(int x, int y, int z) {
        BlockState state = level.getBlockState(cursor.set(x, y, z));
        if (isLog(state)) {
            return placedLog.test(cursor) ? Kind.OTHER : Kind.LOG;
        }
        if (state.is(BlockTags.LEAVES)) {
            boolean persistent = state.hasProperty(LeavesBlock.PERSISTENT) && state.getValue(LeavesBlock.PERSISTENT);
            return persistent ? Kind.OTHER : Kind.NATURAL_LEAVES;
        }
        if (state.is(Blocks.NETHER_WART_BLOCK) || state.is(Blocks.WARPED_WART_BLOCK) || state.is(Blocks.SHROOMLIGHT)) {
            return Kind.NATURAL_LEAVES;
        }
        return Kind.OTHER;
    }

    @Override
    public int leafDistance(int x, int y, int z) {
        BlockState state = level.getBlockState(cursor.set(x, y, z));
        return state.hasProperty(LeavesBlock.DISTANCE) ? state.getValue(LeavesBlock.DISTANCE) : LeavesBlock.DECAY_DISTANCE;
    }

    public static boolean isLog(BlockState state) {
        return state.is(BlockTags.LOGS);
    }

    public static Tree.Pos pos(BlockPos pos) {
        return new Tree.Pos(pos.getX(), pos.getY(), pos.getZ());
    }

    public static BlockPos blockPos(Tree.Pos pos) {
        return new BlockPos(pos.x(), pos.y(), pos.z());
    }
}
