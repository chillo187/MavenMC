package net.mavenmc.monsters.lanternslime;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** A Lantern Slime in a swarm floats near its leader, each at its own place around it (like a school of fish). */
final class SwarmFollowGoal extends Goal {
    private final LanternSlime slime;
    private int recalc;

    SwarmFollowGoal(LanternSlime slime) {
        this.slime = slime;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return slime.isFollower() && slime.distanceToSqr(slime.swarmPlace()) > 1.5;
    }

    @Override
    public boolean canContinueToUse() {
        return slime.isFollower() && slime.distanceToSqr(slime.swarmPlace()) > 0.6;
    }

    @Override
    public void start() {
        recalc = 0;
    }

    @Override
    public void tick() {
        if (--recalc <= 0) {
            recalc = 10;
            Vec3 place = slime.swarmPlace();
            slime.getNavigation().moveTo(slime.getNavigation().createPath(BlockPos.containing(place), 0), 1.0);
        }
    }

    @Override
    public void stop() {
        slime.getNavigation().stop();
    }
}
