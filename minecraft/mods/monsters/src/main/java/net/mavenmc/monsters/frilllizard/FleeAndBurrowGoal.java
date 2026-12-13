package net.mavenmc.monsters.frilllizard;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

/**
 * Owner 2026-12-13: attacked (and untamed), the Frill Lizard flees very fast from its attacker, then buries itself -
 * into the wall it runs into, or after 2.5 s into the ground - and is gone.
 */
public class FleeAndBurrowGoal extends Goal {
    private final FrillLizard lizard;

    public FleeAndBurrowGoal(FrillLizard lizard) {
        this.lizard = lizard;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return lizard.fleeTicks > 0 && !lizard.isTame() && !lizard.isBurrowing();
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        lizard.fleeTicks--;
        if (lizard.horizontalCollision && lizard.fleeTicks < FrillLizard.FLEE_TICKS - 5) {
            lizard.startBurrow(FrillLizard.BURROW_WALL);
            return;
        }
        if (lizard.fleeTicks <= 0) {
            lizard.startBurrow(FrillLizard.BURROW_GROUND);
            return;
        }
        if (lizard.getNavigation().isDone()) {
            Vec3 from = lizard.fleeFrom != null ? lizard.fleeFrom.position() : lizard.position();
            Vec3 away = DefaultRandomPos.getPosAway(lizard, 16, 7, from);
            if (away != null) {
                lizard.getNavigation().moveTo(away.x, away.y, away.z, FrillLizard.FLEE_SPEED);
            }
        }
    }
}
