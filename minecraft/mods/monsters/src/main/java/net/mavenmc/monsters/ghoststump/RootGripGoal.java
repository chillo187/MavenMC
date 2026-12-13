package net.mavenmc.monsters.ghoststump;

import java.util.EnumSet;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * Root grip: every 12 s, with its target within 8 blocks and in sight, the Ghost Stump stands still, raises both
 * branches and slams them down after 0.55 s; roots hold the target if it is still within 9 blocks (Slowness III,
 * 2 s).
 */
final class RootGripGoal extends Goal {
    static final int COOLDOWN = 240;
    static final int SLAM_AT = 11;
    static final int DURATION = 20;
    static final int HOLD_TICKS = 40;
    static final double RANGE = 8.0;
    private final GhostStump stump;
    private int readyAt = 60;
    private int ticks;

    RootGripGoal(GhostStump stump) {
        this.stump = stump;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = stump.getTarget();
        return target != null && target.isAlive() && stump.tickCount >= readyAt
                && stump.distanceToSqr(target) <= RANGE * RANGE && stump.getSensing().hasLineOfSight(target);
    }

    @Override
    public boolean canContinueToUse() {
        return ticks < DURATION;
    }

    @Override
    public void start() {
        ticks = 0;
        stump.getNavigation().stop();
        stump.level().broadcastEntityEvent(stump, GhostStump.EVENT_ROOTS);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        ticks++;
        LivingEntity target = stump.getTarget();
        if (target != null) {
            stump.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (ticks == SLAM_AT && stump.distanceToSqr(target) <= 9.0 * 9.0
                    && stump.level() instanceof ServerLevel level) {
                stump.rootGrip(level, target);
            }
        }
    }

    @Override
    public void stop() {
        readyAt = stump.tickCount + COOLDOWN;
    }
}
