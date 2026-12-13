package net.mavenmc.monsters.blossommoth;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Flying over the meadow: now and then the moth picks a point up to 10 blocks away, 1.5 to 4 blocks above the ground. */
final class MothWanderGoal extends Goal {
    private final BlossomMoth moth;

    MothWanderGoal(BlossomMoth moth) {
        this.moth = moth;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return moth.getTarget() == null && moth.getNavigation().isDone() && moth.getRandom().nextInt(20) == 0;
    }

    @Override
    public boolean canContinueToUse() {
        return moth.getTarget() == null && moth.getNavigation().isInProgress();
    }

    @Override
    public void start() {
        Vec3 target = pickTarget();
        if (target != null) {
            moth.getNavigation().moveTo(moth.getNavigation().createPath(BlockPos.containing(target), 0), 1.0);
        }
    }

    private Vec3 pickTarget() {
        for (int attempt = 0; attempt < 10; attempt++) {
            double x = moth.getX() + (moth.getRandom().nextDouble() * 2.0 - 1.0) * 10.0;
            double z = moth.getZ() + (moth.getRandom().nextDouble() * 2.0 - 1.0) * 10.0;
            BlockPos column = BlockPos.containing(x, moth.getY() + 2.0, z);
            int down = 0;
            while (down < 12 && moth.level().getBlockState(column.below(down + 1)).isAir()) {
                down++;
            }
            if (down >= 12) {
                continue;               // no ground below: stay over the meadow
            }
            double ground = column.getY() - down;
            double y = ground + 1.5 + moth.getRandom().nextDouble() * 2.5;
            BlockPos at = BlockPos.containing(x, y, z);
            if (moth.level().getBlockState(at).isAir()) {
                return new Vec3(x, y, z);
            }
        }
        return null;
    }
}
