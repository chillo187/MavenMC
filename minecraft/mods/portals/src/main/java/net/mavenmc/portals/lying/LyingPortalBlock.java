package net.mavenmc.portals.lying;

import java.util.Optional;
import net.mavenmc.portals.color.PortalColors;
import net.mavenmc.portals.destination.Destinations;
import net.mavenmc.portals.frame.PortalFrames;
import net.mavenmc.portals.frequency.Frequencies;
import net.mavenmc.portals.shape.FreeShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The vanilla nether portal block, lying flat (owner decision 2026-12-11: "the nether portal block 1:1, only turned").
 * Extends vanilla's block and copies its properties, so look, light, sounds, particles, piglins, waiting time and the
 * purple screen effect are vanilla's. Only three things differ: the lying shape, closing when its floor ring breaks, and
 * the destination (reference: Custom Nether Portals' horizontal nether portal).
 */
public final class LyingPortalBlock extends NetherPortalBlock {
    private static final VoxelShape SHAPE = Block.box(0.0, 6.0, 0.0, 16.0, 10.0, 16.0);

    public LyingPortalBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Closes the portal when its floor ring breaks (destroyed frame = destroyed portal). */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
                                     BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        if (direction.getAxis().isHorizontal() && !neighborState.is(this) && !FreeShapes.closedLying(level, pos, state)
                && !PortalFrames.keepsOpen(level, pos, state)) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    @Override
    public TeleportTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
        Optional<Frequencies.Travel> frequency = Destinations.travel(level, entity, pos);
        if (frequency.isPresent()) {
            return frequency.get().transition();
        }
        PortalColors.startJourney(level.getBlockState(pos));
        net.mavenmc.portals.style.PortalStyles.startJourney(level, pos);
        try {
            return LyingTravel.destination(level, entity);
        } finally {
            PortalColors.endJourney();
        }
    }
}
