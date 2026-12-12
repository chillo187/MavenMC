package net.mavenmc.monsters.magmamonitor;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * Special attack of the concept sheet: a short-range fire breath. When its target is a few blocks away and in sight,
 * the Magma Monitor stops, faces it and breathes fire for {@link MagmaMonitor#BREATH_TICKS} ticks (damage and
 * particles in {@link MagmaMonitor}), then waits {@link MagmaMonitor#BREATH_COOLDOWN_TICKS} ticks. At bite range it
 * bites instead (melee goal, lower priority).
 */
final class FireBreathGoal extends Goal {
    private final MagmaMonitor monitor;
    private LivingEntity target;

    FireBreathGoal(MagmaMonitor monitor) {
        this.monitor = monitor;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity current = monitor.getTarget();
        if (current == null || !current.isAlive() || !monitor.canBreatheFire()
                || monitor.getRandom().nextInt(10) != 0) {
            return false;
        }
        double distance = monitor.distanceTo(current);
        return distance >= MagmaMonitor.BREATH_MIN_DISTANCE && distance <= MagmaMonitor.BREATH_RANGE - 0.5
                && monitor.hasLineOfSight(current);
    }

    @Override
    public boolean canContinueToUse() {
        return monitor.isAlive() && monitor.isBreathingFire() && monitor.breathTicks() < MagmaMonitor.BREATH_TICKS;
    }

    @Override
    public void start() {
        target = monitor.getTarget();
        monitor.getNavigation().stop();
        monitor.startFireBreath();
    }

    @Override
    public void stop() {
        monitor.stopFireBreath();
        target = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        monitor.getNavigation().stop();
        if (target != null && target.isAlive()) {
            monitor.getLookControl().setLookAt(target, 30.0F, 30.0F);
        }
    }
}
