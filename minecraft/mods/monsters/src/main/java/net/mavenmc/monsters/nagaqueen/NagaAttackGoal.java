package net.mavenmc.monsters.nagaqueen;

import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * The Naga Queen's fight, as the Twilight Forest Naga fights: she circles her target, then rears up, hisses and
 * charges; a target that comes close is bitten.
 */
public class NagaAttackGoal extends Goal {
    enum Phase { CIRCLE, HISS, CHARGE }

    static final double CIRCLE_RADIUS = 7.0;
    static final double BITE_RANGE = 3.5;
    static final int HISS_TICKS = 20;
    static final int CHARGE_TICKS = 40;
    static final double CHARGE_SPEED = 2.2;
    static final double CHARGE_HIT = 2.4;

    private final NagaQueen naga;
    private Phase phase = Phase.CIRCLE;
    private int ticks;
    private int circleTicks;
    private int biteCooldown;
    private double angle;
    private Vec3 chargeTo;

    public NagaAttackGoal(NagaQueen naga) {
        this.naga = naga;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = naga.getTarget();
        return target != null && target.isAlive();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        enter(Phase.CIRCLE);
        Vec3 from = naga.position().subtract(naga.getTarget().position());
        angle = Math.atan2(from.z, from.x);
    }

    @Override
    public void stop() {
        naga.getNavigation().stop();
    }

    private void enter(Phase next) {
        phase = next;
        ticks = 0;
        if (next == Phase.CIRCLE) {
            circleTicks = 60 + naga.getRandom().nextInt(41);
        }
    }

    public Phase phase() {
        return phase;
    }

    @Override
    public void tick() {
        LivingEntity target = naga.getTarget();
        if (target == null || !(naga.level() instanceof ServerLevel level)) {
            return;
        }
        ticks++;
        if (biteCooldown > 0) {
            biteCooldown--;
        }
        double speed = naga.speedFactor();
        naga.getLookControl().setLookAt(target, 30.0F, 30.0F);
        switch (phase) {
            case CIRCLE -> {
                if (ticks % 10 == 1) {
                    angle += Math.toRadians(45.0);
                    Vec3 p = target.position().add(Math.cos(angle) * CIRCLE_RADIUS, 0.0, Math.sin(angle) * CIRCLE_RADIUS);
                    naga.getNavigation().moveTo(p.x, p.y, p.z, 1.2 * speed);
                }
                if (biteCooldown <= 0 && naga.distanceTo(target) <= BITE_RANGE) {
                    naga.doHurtTarget(level, target);
                    biteCooldown = 20;
                }
                if (ticks >= circleTicks) {
                    naga.getNavigation().stop();
                    naga.hiss();
                    enter(Phase.HISS);
                }
            }
            case HISS -> {
                naga.getNavigation().stop();
                if (ticks >= HISS_TICKS) {
                    Vec3 dir = target.position().subtract(naga.position()).multiply(1.0, 0.0, 1.0).normalize();
                    chargeTo = target.position().add(dir.scale(4.0));
                    enter(Phase.CHARGE);
                }
            }
            case CHARGE -> {
                naga.getMoveControl().setWantedPosition(chargeTo.x, chargeTo.y, chargeTo.z, CHARGE_SPEED * speed);
                if (naga.distanceTo(target) <= CHARGE_HIT) {
                    if (naga.doHurtTarget(level, target)) {
                        Vec3 push = target.position().subtract(naga.position()).multiply(1.0, 0.0, 1.0).normalize();
                        target.setDeltaMovement(target.getDeltaMovement().add(push.x * 1.5, 0.5, push.z * 1.5));
                        target.hurtMarked = true;
                    }
                    enter(Phase.CIRCLE);
                } else if (ticks >= CHARGE_TICKS || (ticks > 5 && naga.horizontalCollision)
                        || naga.position().distanceToSqr(chargeTo) < 1.0) {
                    enter(Phase.CIRCLE);
                }
            }
        }
    }
}
