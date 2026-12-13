package net.mavenmc.monsters.forestspider;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Wall rest (owner 2026-12-13: climb less, not always to the very top; stay part of the way up for a while and climb
 * down again; about 80 % of the time on the ground, 20 % on walls): now and then a Forest Spider without a target
 * walks to a tree trunk (or another wall at least 2 blocks high) within 8 blocks, climbs 1.5 to 4 blocks up it - never
 * over the top - waits there 4 to 10 s and climbs down again. After that it stays on the ground for 45 to 75 s.
 */
final class WallRestGoal extends Goal {
    static final int RANGE = 8;
    static final double CLIMB_SPEED = 0.2;      // the vanilla climbing speed
    static final double DOWN_SPEED = 0.08;
    private final ForestSpider spider;
    private BlockPos spot;
    private Direction toWall;
    private int phase;            // 0 walking there, 1 climbing up, 2 waiting, 3 climbing down
    private int ticks;
    private int waitFor;
    private double climbTo;
    private int readyAt = 400;

    WallRestGoal(ForestSpider spider) {
        this.spider = spider;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (spider.getTarget() != null || spider.isVehicle() || !spider.onGround() || spider.tickCount < readyAt
                || spider.getRandom().nextInt(40) != 0) {
            return false;
        }
        return findSpot();
    }

    @Override
    public boolean canContinueToUse() {
        return spot != null && spider.getTarget() == null && !(phase == 3 && spider.onGround() && ticks > 5)
                && ticks < 600;
    }

    @Override
    public void start() {
        phase = 0;
        ticks = 0;
        waitFor = 80 + spider.getRandom().nextInt(120);
        climbTo = spot.getY() + 1.5 + spider.getRandom().nextDouble() * 2.5;
        spider.getNavigation().moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 1.0);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        ticks++;
        if (phase == 0) {
            double dx = spot.getX() + 0.5 - spider.getX();
            double dz = spot.getZ() + 0.5 - spider.getZ();
            if (dx * dx + dz * dz < 0.8 * 0.8 || (spider.horizontalCollision && dx * dx + dz * dz < 2.0 * 2.0)) {
                spider.getNavigation().stop();
                spider.onWallRest = true;
                phase = 1;
                ticks = 0;
            } else if (spider.getNavigation().isDone()) {
                spider.getNavigation().moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 1.0);
            }
            return;
        }
        face();
        if (phase == 1) {
            // pressing against the wall makes it climb (the vanilla ladder rule); stop part of the way, or under the top
            BlockPos head = BlockPos.containing(spider.getX(), spider.getY() + 1.2, spider.getZ());
            boolean wallGoesOn = wall(head.relative(toWall));
            if (spider.getY() < climbTo && wallGoesOn && ticks < 100) {
                spider.setDeltaMovement(toWall.getStepX() * 0.08, CLIMB_SPEED, toWall.getStepZ() * 0.08);
            } else {
                phase = 2;
                ticks = 0;
            }
        } else if (phase == 2) {
            spider.setNoGravity(true);
            spider.setDeltaMovement(0.0, 0.0, 0.0);
            if (ticks >= waitFor) {
                spider.setNoGravity(false);
                phase = 3;
                ticks = 0;
            }
        } else {
            spider.setDeltaMovement(0.0, -DOWN_SPEED, 0.0);     // no push into the wall: the ladder rule would lift it
            spider.resetFallDistance();
        }
    }

    /** Facing the wall it sits on. */
    private void face() {
        float yaw = toWall.toYRot();
        spider.setYRot(yaw);
        spider.setYBodyRot(yaw);
        spider.setYHeadRot(yaw);
    }

    @Override
    public void stop() {
        spider.onWallRest = false;
        spider.setNoGravity(false);
        spot = null;
        readyAt = spider.tickCount + 900 + spider.getRandom().nextInt(600);
    }

    private boolean wall(BlockPos pos) {
        BlockState state = spider.level().getBlockState(pos);
        return !state.isAir() && !state.is(BlockTags.LEAVES) && state.isFaceSturdy(spider.level(), pos, Direction.UP);
    }

    /** The nearest place on the ground in front of a trunk (else a wall) at least 2 blocks high. */
    private boolean findSpot() {
        BlockPos origin = spider.blockPosition();
        BlockPos best = null;
        Direction bestDir = null;
        double bestDistance = Double.MAX_VALUE;
        boolean bestIsLog = false;
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-RANGE, -2, -RANGE), origin.offset(RANGE, 2, RANGE))) {
            BlockState state = spider.level().getBlockState(pos);
            boolean log = state.is(BlockTags.LOGS);
            if (!(log || wall(pos)) || (bestIsLog && !log)) {
                continue;
            }
            if (!wall(pos.above()) && !spider.level().getBlockState(pos.above()).is(BlockTags.LOGS)) {
                continue;
            }
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos front = pos.relative(dir);
                if (!spider.level().getBlockState(front).isAir() || !spider.level().getBlockState(front.above()).isAir()
                        || spider.level().getBlockState(front.below()).isAir()) {
                    continue;
                }
                double d = front.distSqr(origin) + spider.getRandom().nextInt(8);
                if ((log && !bestIsLog) || d < bestDistance) {
                    bestDistance = d;
                    best = front.immutable();
                    bestDir = dir.getOpposite();
                    bestIsLog = log;
                }
            }
        }
        spot = best;
        toWall = bestDir;
        return spot != null;
    }
}
