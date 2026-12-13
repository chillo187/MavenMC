package net.mavenmc.monsters.frilllizard;

import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Owner 2026-12-13: the untamed Frill Lizard runs away from players who come within 10 blocks without sneaking - very
 * fast when they are close. Sneaking players can walk up to it (to tame it). Unlike the vanilla avoid goal this also
 * counts players in creative mode, so it behaves the same for everyone.
 */
public class FleePlayerGoal extends Goal {
    static final double RANGE = 10.0;
    private static final double WALK = 1.4;
    private static final double SPRINT = 2.0;

    private final FrillLizard lizard;
    private Player from;

    public FleePlayerGoal(FrillLizard lizard) {
        this.lizard = lizard;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (lizard.isTame() || lizard.isBurrowing() || lizard.isVehicle()) {
            return false;
        }
        from = lizard.level().getEntitiesOfClass(Player.class, lizard.getBoundingBox().inflate(RANGE),
                        lizard::fearsPlayer).stream()
                .min(Comparator.comparingDouble(lizard::distanceToSqr)).orElse(null);
        return from != null && runAway();
    }

    private boolean runAway() {
        Vec3 away = DefaultRandomPos.getPosAway(lizard, 16, 7, from.position());
        if (away == null || from.distanceToSqr(away) < from.distanceToSqr(lizard)) {
            return false;
        }
        return lizard.getNavigation().moveTo(away.x, away.y, away.z, WALK);
    }

    @Override
    public boolean canContinueToUse() {
        return !lizard.getNavigation().isDone() && from != null && lizard.fearsPlayer(from)
                && lizard.distanceToSqr(from) < RANGE * RANGE * 2.0;
    }

    @Override
    public void tick() {
        lizard.getNavigation().setSpeedModifier(lizard.distanceToSqr(from) < 25.0 ? SPRINT : WALK);
    }

    @Override
    public void stop() {
        from = null;
    }
}
