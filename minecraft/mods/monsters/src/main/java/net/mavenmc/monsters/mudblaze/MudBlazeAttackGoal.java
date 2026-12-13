package net.mavenmc.monsters.mudblaze;

import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * The vanilla blaze's attack, with mud instead of fire (same timing as Blaze.BlazeAttackGoal): close up it hits
 * with its body; further away it charges for 3 s (mud crumbles from it), throws three mud balls 0.3 s apart, then
 * rests for 5 s. It keeps its distance while it can see the target and follows it when it cannot.
 */
final class MudBlazeAttackGoal extends Goal {
    static final int CHARGE_TICKS = 60;
    static final int SHOT_INTERVAL_TICKS = 6;
    static final int REST_TICKS = 100;
    static final int SHOTS = 3;

    private final MudBlaze blaze;
    private int attackStep;
    private int attackTime;
    private int lastSeen;

    MudBlazeAttackGoal(MudBlaze blaze) {
        this.blaze = blaze;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = blaze.getTarget();
        return target != null && target.isAlive() && blaze.canAttack(target);
    }

    @Override
    public void start() {
        attackStep = 0;
    }

    @Override
    public void stop() {
        blaze.setCharged(false);
        lastSeen = 0;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        attackTime--;
        LivingEntity target = blaze.getTarget();
        if (target == null) {
            return;
        }
        boolean canSee = blaze.getSensing().hasLineOfSight(target);
        lastSeen = canSee ? 0 : lastSeen + 1;
        double distanceSqr = blaze.distanceToSqr(target);
        if (distanceSqr < 4.0) {
            if (!canSee) {
                return;
            }
            if (attackTime <= 0) {
                attackTime = 20;
                blaze.doHurtTarget((ServerLevel) blaze.level(), target);
            }
            blaze.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1.0);
        } else if (distanceSqr < followDistance() * followDistance() && canSee) {
            if (attackTime <= 0) {
                attackStep++;
                if (attackStep == 1) {
                    attackTime = CHARGE_TICKS;
                    blaze.setCharged(true);
                } else if (attackStep <= SHOTS + 1) {
                    attackTime = SHOT_INTERVAL_TICKS;
                } else {
                    attackTime = REST_TICKS;
                    attackStep = 0;
                    blaze.setCharged(false);
                }
                if (attackStep > 1) {
                    blaze.throwMudBall(target);
                }
            }
            blaze.getLookControl().setLookAt(target, 10.0F, 10.0F);
        } else if (lastSeen < 5) {
            blaze.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1.0);
        }
    }

    private double followDistance() {
        return blaze.getAttributeValue(Attributes.FOLLOW_RANGE);
    }
}
