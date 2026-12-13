package net.mavenmc.monsters.lanternslime;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * Slow drifting of a Lantern Slime that leads a swarm or is alone: now and then it picks a point up to 8 blocks
 * away, 2 to 5 blocks above the ground, and floats there.
 */
final class LanternWanderGoal extends Goal {
    private final LanternSlime slime;

    LanternWanderGoal(LanternSlime slime) {
        this.slime = slime;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return !slime.isFollower() && slime.getNavigation().isDone() && slime.getRandom().nextInt(40) == 0;
    }

    @Override
    public boolean canContinueToUse() {
        return !slime.isFollower() && slime.getNavigation().isInProgress();
    }

    @Override
    public void start() {
        Vec3 target = pickTarget();
        if (target != null) {
            slime.getNavigation().moveTo(slime.getNavigation().createPath(BlockPos.containing(target), 0), 1.0);
        }
    }

    private Vec3 pickTarget() {
        for (int attempt = 0; attempt < 10; attempt++) {
            double x = slime.getX() + (slime.getRandom().nextDouble() * 2.0 - 1.0) * 8.0;
            double z = slime.getZ() + (slime.getRandom().nextDouble() * 2.0 - 1.0) * 8.0;
            BlockPos column = BlockPos.containing(x, slime.getY() + 2.0, z);
            int down = 0;
            while (down < 12 && slime.level().getBlockState(column.below(down + 1)).isAir()) {
                down++;
            }
            if (down >= 12) {
                continue;               // no ground below: stay near the ground instead of drifting off
            }
            double ground = column.getY() - down;
            double y = ground + 2.0 + slime.getRandom().nextDouble() * 3.0;
            BlockPos at = BlockPos.containing(x, y, z);
            if (slime.level().getBlockState(at).isAir() && slime.level().getBlockState(at.above()).isAir()) {
                return new Vec3(x, y, z);
            }
        }
        return null;
    }
}
