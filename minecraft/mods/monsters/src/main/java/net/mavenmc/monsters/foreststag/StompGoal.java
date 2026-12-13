package net.mavenmc.monsters.foreststag;

import java.util.EnumSet;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * The stomp (sheet: "stomps the ground and knocks back nearby enemies"): when its target is close, the stag rears up
 * and comes down after half a second; everything around it is thrown back. Then it rests for 4 s before it can stomp
 * again.
 */
final class StompGoal extends Goal {
    static final int WIND_UP = 10;
    static final int DURATION = 20;
    static final int COOLDOWN = 80;
    private final ForestStag stag;
    private int ticks;
    private int readyAt;

    StompGoal(ForestStag stag) {
        this.stag = stag;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = stag.getTarget();
        return target != null && target.isAlive() && stag.tickCount >= readyAt && stag.onGround()
                && stag.distanceToSqr(target) <= 2.6 * 2.6;
    }

    @Override
    public boolean canContinueToUse() {
        return ticks < DURATION;
    }

    @Override
    public void start() {
        ticks = 0;
        stag.getNavigation().stop();
        stag.level().broadcastEntityEvent(stag, ForestStag.EVENT_STOMP);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        ticks++;
        LivingEntity target = stag.getTarget();
        if (target != null) {
            stag.getLookControl().setLookAt(target, 30.0F, 30.0F);
        }
        if (ticks == WIND_UP && stag.level() instanceof ServerLevel level) {
            stag.stomp(level);
        }
    }

    @Override
    public void stop() {
        readyAt = stag.tickCount + COOLDOWN;
    }
}
