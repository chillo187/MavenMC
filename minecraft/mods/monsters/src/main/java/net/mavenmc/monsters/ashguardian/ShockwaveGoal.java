package net.mavenmc.monsters.ashguardian;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * Special attack of the concept sheet: the ash shockwave. When its target stands close, the Ash Guardian stops,
 * raises both fists and drives them into the ground (timing, damage and particles in {@link AshGuardian}), then
 * waits {@link AshGuardian#SHOCKWAVE_COOLDOWN_TICKS} ticks.
 */
final class ShockwaveGoal extends Goal {
    private final AshGuardian guardian;
    private LivingEntity target;

    ShockwaveGoal(AshGuardian guardian) {
        this.guardian = guardian;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity current = guardian.getTarget();
        if (current == null || !current.isAlive() || !guardian.canShockwave() || guardian.getRandom().nextInt(6) != 0) {
            return false;
        }
        return guardian.distanceTo(current) <= AshGuardian.SHOCKWAVE_RADIUS - 1.0;
    }

    @Override
    public boolean canContinueToUse() {
        return guardian.isAlive() && guardian.isShockwaving()
                && guardian.shockwaveTicks() < AshGuardian.SHOCKWAVE_TICKS;
    }

    @Override
    public void start() {
        target = guardian.getTarget();
        guardian.getNavigation().stop();
        guardian.startShockwave();
    }

    @Override
    public void stop() {
        guardian.stopShockwave();
        target = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        guardian.getNavigation().stop();
        if (target != null && target.isAlive() && guardian.shockwaveTicks() < AshGuardian.SHOCKWAVE_IMPACT_TICK) {
            guardian.getLookControl().setLookAt(target, 30.0F, 30.0F);
        }
    }
}
