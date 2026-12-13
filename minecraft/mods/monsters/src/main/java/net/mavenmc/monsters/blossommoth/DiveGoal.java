package net.mavenmc.monsters.blossommoth;

import java.util.EnumSet;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * The dive (sheet: "dive at the target"): the angry moth climbs to 3 blocks above its target, circles there for 2 to
 * 4 s, folds its wings and dives; the first touch hurts and blinds with pollen. Then it climbs again - after 1 to 3
 * dives it leaves its target alone.
 */
final class DiveGoal extends Goal {
    static final double HEIGHT = 3.0;
    static final int MAX_DIVE = 40;
    private final BlossomMoth moth;
    private int circleTicks;
    private int diveTicks;
    private boolean diving;

    DiveGoal(BlossomMoth moth) {
        this.moth = moth;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = moth.getTarget();
        return target != null && target.isAlive();
    }

    @Override
    public void start() {
        startCircling();
    }

    private void startCircling() {
        diving = false;
        circleTicks = 40 + moth.getRandom().nextInt(40);
    }

    @Override
    public void stop() {
        moth.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = moth.getTarget();
        if (target == null) {
            return;
        }
        moth.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (!diving) {
            float angle = (moth.tickCount + moth.getId()) * 0.05F;
            double x = target.getX() + Math.cos(angle) * 2.0;
            double z = target.getZ() + Math.sin(angle) * 2.0;
            moth.getMoveControl().setWantedPosition(x, target.getY() + HEIGHT, z, 1.0);
            if (--circleTicks <= 0 && moth.getSensing().hasLineOfSight(target)) {
                diving = true;
                diveTicks = 0;
                moth.level().broadcastEntityEvent(moth, BlossomMoth.EVENT_DIVE);
            }
            return;
        }
        diveTicks++;
        moth.getMoveControl().setWantedPosition(target.getX(), target.getY() + target.getBbHeight() * 0.5,
                target.getZ(), 3.0);
        double reach = moth.getBbWidth() * 0.5 + target.getBbWidth() * 0.5 + 0.5;
        if (moth.distanceToSqr(target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ())
                <= reach * reach && moth.level() instanceof ServerLevel level) {
            moth.doHurtTarget(level, target);
            startCircling();
            moth.diveDone();
        } else if (diveTicks > MAX_DIVE) {
            startCircling();
            moth.diveDone();
        }
    }
}
