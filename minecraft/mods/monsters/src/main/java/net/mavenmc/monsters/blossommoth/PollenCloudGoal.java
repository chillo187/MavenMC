package net.mavenmc.monsters.blossommoth;

import java.util.EnumSet;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * The pollen cloud (sheet: "pollen cloud causing brief blindness"): when its target is within 3 blocks the angry moth
 * stops, claps its wings twice and shakes out a cloud of pollen; then it can do it again after 8 s.
 */
final class PollenCloudGoal extends Goal {
    static final int RELEASE_AT = 10;
    static final int DURATION = 24;
    static final int COOLDOWN = 160;
    private final BlossomMoth moth;
    private int ticks;
    private int readyAt = 40;

    PollenCloudGoal(BlossomMoth moth) {
        this.moth = moth;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = moth.getTarget();
        return target != null && target.isAlive() && moth.tickCount >= readyAt
                && moth.distanceToSqr(target) <= BlossomMoth.POLLEN_RADIUS * BlossomMoth.POLLEN_RADIUS;
    }

    @Override
    public boolean canContinueToUse() {
        return ticks < DURATION;
    }

    @Override
    public void start() {
        ticks = 0;
        moth.getNavigation().stop();
        moth.level().broadcastEntityEvent(moth, BlossomMoth.EVENT_POLLEN);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        ticks++;
        moth.setDeltaMovement(moth.getDeltaMovement().scale(0.6));
        if (ticks == RELEASE_AT && moth.level() instanceof ServerLevel level) {
            moth.releasePollen(level);
        }
    }

    @Override
    public void stop() {
        readyAt = moth.tickCount + COOLDOWN;
    }
}
