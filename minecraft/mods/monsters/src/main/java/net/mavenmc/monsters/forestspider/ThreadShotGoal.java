package net.mavenmc.monsters.forestspider;

import java.util.EnumSet;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * The spider thread (owner 2026-12-13): every 10 s, when its target is at least 4 and at most 15 blocks away (the
 * skeleton's reach) and in sight, the Forest Spider tips its abdomen up and shoots a thread. It keeps walking and
 * fighting meanwhile - the goal takes neither movement nor looking. If the target has come closer than 4 blocks by
 * the moment of the shot, it does not shoot (close up it only bites).
 */
final class ThreadShotGoal extends Goal {
    static final int COOLDOWN = 200;
    static final int SHOOT_AT = 6;
    static final double MIN_RANGE = 4.0;
    static final double MAX_RANGE = 15.0;
    private final ForestSpider spider;
    private int readyAt = 60;
    private int ticks;

    ThreadShotGoal(ForestSpider spider) {
        this.spider = spider;
        setFlags(EnumSet.noneOf(Flag.class));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = spider.getTarget();
        if (target == null || !target.isAlive() || spider.tickCount < readyAt) {
            return false;
        }
        double d = spider.distanceToSqr(target);
        return d >= MIN_RANGE * MIN_RANGE && d <= MAX_RANGE * MAX_RANGE && spider.getSensing().hasLineOfSight(target);
    }

    @Override
    public boolean canContinueToUse() {
        return ticks < SHOOT_AT && spider.getTarget() != null;
    }

    @Override
    public void start() {
        ticks = 0;
        spider.level().broadcastEntityEvent(spider, ForestSpider.EVENT_SHOOT);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        ticks++;
        LivingEntity target = spider.getTarget();
        if (ticks == SHOOT_AT && target != null && spider.distanceToSqr(target) >= MIN_RANGE * MIN_RANGE) {
            spider.shootThread(target);
        }
    }

    @Override
    public void stop() {
        readyAt = spider.tickCount + COOLDOWN;
    }
}
