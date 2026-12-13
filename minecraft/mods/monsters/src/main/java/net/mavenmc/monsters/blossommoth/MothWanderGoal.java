package net.mavenmc.monsters.blossommoth;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * Flying over the meadow like a butterfly: after a rest of a few seconds the moth flutters to a point up to 6 blocks
 * away, 1 to 2.5 blocks above the ground. A moth that has got high up (more than 4 blocks over the ground, or no ground
 * in sight) comes down again first.
 */
final class MothWanderGoal extends Goal {
    private final BlossomMoth moth;

    MothWanderGoal(BlossomMoth moth) {
        this.moth = moth;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return moth.getTarget() == null && moth.getNavigation().isDone() && moth.getRandom().nextInt(60) == 0;
    }

    @Override
    public boolean canContinueToUse() {
        return moth.getTarget() == null && moth.getNavigation().isInProgress();
    }

    @Override
    public void start() {
        Vec3 target = pickTarget();
        if (target != null) {
            moth.getNavigation().moveTo(moth.getNavigation().createPath(BlockPos.containing(target), 0), 0.8);
        }
    }

    private Vec3 pickTarget() {
        double reach = groundBelow(moth.blockPosition(), 32) < 0 || heightOverGround() > 4.0 ? 2.0 : 6.0;
        for (int attempt = 0; attempt < 10; attempt++) {
            double x = moth.getX() + (moth.getRandom().nextDouble() * 2.0 - 1.0) * reach;
            double z = moth.getZ() + (moth.getRandom().nextDouble() * 2.0 - 1.0) * reach;
            BlockPos column = BlockPos.containing(x, moth.getY() + 1.0, z);
            int ground = groundBelow(column, 32);
            if (ground < 0) {
                continue;               // no ground below: stay over the meadow
            }
            double y = ground + 1.0 + moth.getRandom().nextDouble() * 1.5;
            BlockPos at = BlockPos.containing(x, y, z);
            if (moth.level().getBlockState(at).isAir()) {
                return new Vec3(x, y, z);
            }
        }
        return null;
    }

    /** Height of the moth over the ground below it (large when there is none in reach). */
    private double heightOverGround() {
        int ground = groundBelow(moth.blockPosition(), 32);
        return ground < 0 ? 99.0 : moth.getY() - ground;
    }

    /** Y of the top of the first solid block below the column (searching down to depth blocks), or -1. */
    private int groundBelow(BlockPos column, int depth) {
        for (int down = 0; down < depth; down++) {
            BlockPos pos = column.below(down + 1);
            if (!moth.level().getBlockState(pos).isAir()) {
                return pos.getY() + 1;
            }
        }
        return -1;
    }
}
