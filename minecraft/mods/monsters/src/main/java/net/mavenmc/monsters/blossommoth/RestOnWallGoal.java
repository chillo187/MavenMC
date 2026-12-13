package net.mavenmc.monsters.blossommoth;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Resting on a tree trunk (owner 2026-12-13): now and then a calm moth looks for a log within 8 blocks with free air
 * in front of it - or, with no tree near, any solid wall - flutters there, settles on it upright, climbs up a little
 * (up to 1.5 blocks while the trunk goes on) and rests for 8 to 15 s, only its wings moving slowly. A hit or a new
 * target ends the rest at once.
 */
final class RestOnWallGoal extends Goal {
    static final int RANGE = 8;
    /** Distance of the moth's middle from the wall: more than half its hitbox, so it never sits inside the wall. */
    static final double OFF_WALL = 0.46;
    private final BlossomMoth moth;
    private BlockPos air;
    private Direction out;
    private int phase;          // 0 flying there, 1 climbing, 2 resting
    private int ticks;
    private int restFor;
    private int climbFor;
    private int readyAt = 300;
    private float yaw;

    RestOnWallGoal(BlossomMoth moth) {
        this.moth = moth;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (moth.getTarget() != null || moth.tickCount < readyAt || moth.getRandom().nextInt(80) != 0) {
            return false;
        }
        return findSpot();
    }

    @Override
    public boolean canContinueToUse() {
        return air != null && moth.getTarget() == null && moth.hurtTime == 0 && wallAt(air.relative(out.getOpposite()))
                && (phase < 2 || ticks < restFor) && (phase > 0 || ticks < 300);
    }

    @Override
    public void start() {
        phase = 0;
        ticks = 0;
        restFor = 160 + moth.getRandom().nextInt(140);
        climbFor = 20 + moth.getRandom().nextInt(40);
        yaw = out.getOpposite().toYRot();
        moth.getNavigation().moveTo(spotX(), air.getY() + 0.5, spotZ(), 0.8);
    }

    private double spotX() {
        return air.getX() + 0.5 - out.getStepX() * (0.5 - OFF_WALL);
    }

    private double spotZ() {
        return air.getZ() + 0.5 - out.getStepZ() * (0.5 - OFF_WALL);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        ticks++;
        if (phase == 0) {
            double dx = spotX() - moth.getX();
            double dy = air.getY() + 0.5 - moth.getY();
            double dz = spotZ() - moth.getZ();
            if (dx * dx + dy * dy + dz * dz < 0.4 * 0.4) {
                moth.getNavigation().stop();
                moth.setPos(spotX(), moth.getY(), spotZ());
                moth.setClinging(true);
                phase = 1;
                ticks = 0;
            } else if (moth.getNavigation().isDone()) {
                if (dx * dx + dy * dy + dz * dz < 2.5 * 2.5) {
                    moth.getMoveControl().setWantedPosition(spotX(), air.getY() + 0.5, spotZ(), 0.5);
                } else {
                    moth.getNavigation().moveTo(spotX(), air.getY() + 0.5, spotZ(), 0.8);
                }
            }
            return;
        }
        hold();
        if (phase == 1) {
            BlockPos ahead = BlockPos.containing(moth.getX(), moth.getY() + 0.9, moth.getZ());
            boolean trunkGoesOn = wallAt(ahead.relative(out.getOpposite())) && moth.level().getBlockState(ahead).isAir();
            if (ticks < climbFor && trunkGoesOn) {
                moth.setDeltaMovement(0.0, 0.025, 0.0);
            } else {
                phase = 2;
                ticks = 0;
            }
        } else {
            moth.setDeltaMovement(0.0, 0.0, 0.0);
        }
    }

    /** Sitting on the wall: facing it, not drifting off. */
    private void hold() {
        moth.setYRot(yaw);
        moth.setYBodyRot(yaw);
        moth.setYHeadRot(yaw);
        moth.setXRot(0.0F);
    }

    @Override
    public void stop() {
        moth.setClinging(false);
        air = null;
        readyAt = moth.tickCount + 600 + moth.getRandom().nextInt(600);
    }

    private boolean wallAt(BlockPos pos) {
        BlockState state = moth.level().getBlockState(pos);
        return !state.isAir() && !state.is(BlockTags.LEAVES)
                && state.isFaceSturdy(moth.level(), pos, Direction.UP);
    }

    /** The nearest free spot in front of a log; with no tree near, in front of any solid wall low over the ground. */
    private boolean findSpot() {
        BlockPos origin = moth.blockPosition();
        BlockPos bestLog = null;
        Direction bestLogDir = null;
        double logDistance = Double.MAX_VALUE;
        BlockPos bestWall = null;
        Direction bestWallDir = null;
        double wallDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-RANGE, -3, -RANGE), origin.offset(RANGE, 3, RANGE))) {
            BlockState state = moth.level().getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            boolean log = state.is(BlockTags.LOGS);
            if (!log && (bestLog != null || !wallAt(pos))) {
                continue;
            }
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos front = pos.relative(dir);
                if (!moth.level().getBlockState(front).isAir() || !moth.level().getBlockState(front.above()).isAir()) {
                    continue;
                }
                double d = front.distSqr(origin) + moth.getRandom().nextInt(8);
                if (log && d < logDistance) {
                    logDistance = d;
                    bestLog = front.immutable();
                    bestLogDir = dir;
                } else if (!log && d < wallDistance && !moth.level().getBlockState(front.below()).isAir()) {
                    wallDistance = d;
                    bestWall = front.immutable();
                    bestWallDir = dir;
                }
            }
        }
        air = bestLog != null ? bestLog : bestWall;
        out = bestLog != null ? bestLogDir : bestWallDir;
        return air != null;
    }
}
