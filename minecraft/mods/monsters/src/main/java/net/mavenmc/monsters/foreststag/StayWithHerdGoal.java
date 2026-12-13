package net.mavenmc.monsters.foreststag;

import java.util.EnumSet;
import java.util.List;

import net.minecraft.world.entity.ai.goal.Goal;

/**
 * Small groups (sheet: "lives in small groups"): a stag that has wandered more than 10 blocks from the nearest other
 * stag within 32 blocks walks back towards it, so the stags of a group stay together.
 */
final class StayWithHerdGoal extends Goal {
    static final double KEEP_WITHIN = 10.0;
    static final double LOOK_RANGE = 32.0;
    private final ForestStag stag;
    private ForestStag mate;

    StayWithHerdGoal(ForestStag stag) {
        this.stag = stag;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (stag.getTarget() != null || (stag.tickCount + stag.getId()) % 40 != 0) {
            return false;
        }
        List<ForestStag> near = stag.level().getEntitiesOfClass(ForestStag.class,
                stag.getBoundingBox().inflate(LOOK_RANGE, 8.0, LOOK_RANGE), other -> other != stag && other.isAlive());
        mate = null;
        for (ForestStag other : near) {
            if (mate == null || stag.distanceToSqr(other) < stag.distanceToSqr(mate)) {
                mate = other;
            }
        }
        return mate != null && stag.distanceToSqr(mate) > KEEP_WITHIN * KEEP_WITHIN;
    }

    @Override
    public boolean canContinueToUse() {
        return mate != null && mate.isAlive() && stag.getTarget() == null
                && stag.distanceToSqr(mate) > 4.0 * 4.0 && !stag.getNavigation().isDone();
    }

    @Override
    public void start() {
        stag.getNavigation().moveTo(mate, 1.0);
    }

    @Override
    public void stop() {
        mate = null;
    }
}
