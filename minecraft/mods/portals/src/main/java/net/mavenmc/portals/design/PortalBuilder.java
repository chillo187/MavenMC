package net.mavenmc.portals.design;

import java.util.ArrayList;
import java.util.List;
import net.mavenmc.portals.color.PortalColor;
import net.mavenmc.portals.color.PortalColors;
import net.mavenmc.portals.frame.FrameBlocks;
import net.mavenmc.portals.frame.PortalFrame;
import net.mavenmc.portals.frame.PortalFrameData;
import net.mavenmc.portals.link.PortalBox;
import net.mavenmc.portals.lying.LyingPortals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Builds a designed portal at a Portal Control Block (TP8f, "Build directly"). The control block marks the middle of the
 * bottom frame (owner decision A) and becomes a frame block. An upright portal stands across the control block's
 * facing; a lying portal lies on the control block's level and reaches away from the player (in the facing direction).
 * Nothing is overwritten: every cell must be air or replaceable (grass, snow …), else the build is refused.
 */
public final class PortalBuilder {
    /** Result of a build. */
    public enum Result { BUILT, BLOCKED, INVALID }

    /** Portal and frame blocks are placed without neighbour shape updates, so the frame is never "half done". */
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private PortalBuilder() {
    }

    /** Where the portal cells and frame cells of a design go. */
    public record Plan(List<BlockPos> portal, List<BlockPos> frame) {
    }

    public static Plan plan(BlockPos control, Direction facing, PortalForm form, int width, int height, PortalOrientation orientation) {
        boolean[][] mask = form.mask(width, height);
        int center = (width - 1) / 2;
        List<BlockPos> portal = new ArrayList<>();
        List<BlockPos> frame = new ArrayList<>();
        for (int u = -1; u <= width; u++) {
            for (int v = -1; v <= height; v++) {
                boolean inside = inside(mask, u, v);
                boolean nextTo = false;
                for (int du = -1; du <= 1 && !inside && !nextTo; du++) {
                    for (int dv = -1; dv <= 1; dv++) {
                        if (inside(mask, u + du, v + dv)) {
                            nextTo = true;
                            break;
                        }
                    }
                }
                if (!inside && !nextTo) {
                    continue;
                }
                BlockPos pos = cell(control, facing, orientation, u - center, v + 1);
                (inside ? portal : frame).add(pos);
            }
        }
        return new Plan(portal, frame);
    }

    /** World position of a design cell; (0, 0) is the control block. */
    private static BlockPos cell(BlockPos control, Direction facing, PortalOrientation orientation, int du, int dv) {
        return switch (orientation) {
            case NORTH_SOUTH -> control.offset(du, dv, 0);
            case EAST_WEST -> control.offset(0, dv, du);
            case LYING -> {
                Direction right = facing.getClockWise();
                yield control.relative(right, du).relative(facing, dv);
            }
        };
    }

    private static boolean inside(boolean[][] mask, int u, int v) {
        return u >= 0 && v >= 0 && u < mask.length && v < mask[0].length && mask[u][v];
    }

    public static Result build(ServerLevel level, BlockPos control, Direction facing, PortalForm form, int width, int height,
                               PortalOrientation orientation, PortalColor color, Block frameBlock) {
        if (!PortalForm.validSize(width, height) || !FrameBlocks.allowed(frameBlock) || facing.getAxis().isVertical()) {
            return Result.INVALID;
        }
        Plan plan = plan(control, facing, form, width, height, orientation);
        for (BlockPos pos : plan.portal()) {
            if (!free(level, pos, control)) {
                return Result.BLOCKED;
            }
        }
        for (BlockPos pos : plan.frame()) {
            if (!free(level, pos, control)) {
                return Result.BLOCKED;
            }
        }
        place(level, plan, control, orientation, color, frameBlock);
        return Result.BUILT;
    }

    /**
     * Places frame and surface of a plan (no checks): missing frame blocks are set (the control block becomes one), the
     * surface replaces air or fire. Used by "Build directly" and by finished blueprints.
     */
    public static void place(ServerLevel level, Plan plan, BlockPos control, PortalOrientation orientation, PortalColor color,
                             Block frameBlock) {
        BlockState frame = frameBlock.defaultBlockState();
        BlockState surface = orientation == PortalOrientation.LYING
                ? LyingPortals.block().defaultBlockState()
                : Blocks.NETHER_PORTAL.defaultBlockState().setValue(NetherPortalBlock.AXIS,
                        orientation == PortalOrientation.NORTH_SOUTH ? Direction.Axis.X : Direction.Axis.Z);
        surface = surface.setValue(PortalColors.COLOR, color);
        // Remember the frame first: from now on the portal stays open while its frame is closed in this block, in any
        // form (also obsidian arches or circles with free shapes switched off).
        PortalBox box = box(plan.portal());
        PortalFrameData data = PortalFrameData.get(level.getServer());
        String dim = level.dimension().identifier().toString();
        data.frames().removeIf(f -> f.dimension().equals(dim) && f.box().overlaps(box));
        data.frames().add(new PortalFrame(dim, box, plan.portal().get(0).asLong(), BuiltInRegistries.BLOCK.getKey(frameBlock).toString()));
        data.setDirty();
        for (BlockPos pos : plan.frame()) {
            if (!level.getBlockState(pos).is(frameBlock)) {
                level.setBlock(pos, frame, Block.UPDATE_ALL);
            }
        }
        for (BlockPos pos : plan.portal()) {
            level.setBlock(pos, surface, FLAGS);
        }
    }

    static boolean free(ServerLevel level, BlockPos pos, BlockPos control) {
        if (pos.equals(control)) {
            return true;
        }
        if (!level.isInWorldBounds(pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.canBeReplaced();
    }

    private static PortalBox box(List<BlockPos> cells) {
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (BlockPos p : cells) {
            minX = Math.min(minX, p.getX());
            minY = Math.min(minY, p.getY());
            minZ = Math.min(minZ, p.getZ());
            maxX = Math.max(maxX, p.getX());
            maxY = Math.max(maxY, p.getY());
            maxZ = Math.max(maxZ, p.getZ());
        }
        return new PortalBox(minX, minY, minZ, maxX, maxY, maxZ);
    }
}
