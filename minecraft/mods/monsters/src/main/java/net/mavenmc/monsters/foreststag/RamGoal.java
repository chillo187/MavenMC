package net.mavenmc.monsters.foreststag;

import java.util.EnumSet;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * The ram (sheet: "ram attack with the antlers when provoked"), like the vanilla goat's: from 4 to 14 blocks away the
 * stag stamps and lowers its antlers for a second, then charges at its target; the first touch hurts and throws the
 * target back. A charge ends after 3 s at the latest. Then it can ram again after 3 s.
 */
final class RamGoal extends Goal {
    static final int PREPARE = 20;
    static final int MAX_CHARGE = 60;
    static final int COOLDOWN = 60;
    static final double CHARGE_SPEED = 2.2;
    private final ForestStag stag;
    private int ticks;
    private int readyAt;
    private boolean hit;

    RamGoal(ForestStag stag) {
        this.stag = stag;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = stag.getTarget();
        if (target == null || !target.isAlive() || stag.tickCount < readyAt || !stag.onGround()) {
            return false;
        }
        double d = stag.distanceToSqr(target);
        return d >= 4.0 * 4.0 && d <= 14.0 * 14.0 && stag.getSensing().hasLineOfSight(target);
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = stag.getTarget();
        return !hit && target != null && target.isAlive() && ticks < PREPARE + MAX_CHARGE;
    }

    @Override
    public void start() {
        ticks = 0;
        hit = false;
        stag.getNavigation().stop();
        stag.playSound(SoundEvents.RAVAGER_STEP, 1.0F, 0.9F);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        ticks++;
        LivingEntity target = stag.getTarget();
        if (target == null) {
            return;
        }
        stag.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (ticks < PREPARE) {
            if (ticks % 6 == 0) {
                stag.level().broadcastEntityEvent(stag, ForestStag.EVENT_STOMP);
            }
            return;
        }
        if (ticks == PREPARE) {
            stag.setCharging(true);
        }
        stag.getNavigation().moveTo(target, CHARGE_SPEED);
        double reach = stag.getBbWidth() * 0.5 + target.getBbWidth() * 0.5 + 0.8;
        if (stag.distanceToSqr(target) <= reach * reach && stag.level() instanceof ServerLevel level) {
            hit = true;
            stag.ramHit(level, target);
        }
    }

    @Override
    public void stop() {
        stag.setCharging(false);
        stag.getNavigation().stop();
        readyAt = stag.tickCount + COOLDOWN;
    }
}
