package net.mavenmc.monsters.blossommoth;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * Flying between flowers (sheet: "flies between flowers"): like the bee, the moth looks for a flower within 10
 * blocks, flies to it and hovers just above it for 3 to 6 s, dusting pollen; then it rests from flowers for 10 s.
 */
final class FlowerVisitGoal extends Goal {
    static final int RANGE = 10;
    private final BlossomMoth moth;
    private BlockPos flower;
    private int hoverTicks;
    private int hoverFor;
    private int readyAt;

    FlowerVisitGoal(BlossomMoth moth) {
        this.moth = moth;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (moth.getTarget() != null || moth.tickCount < readyAt || moth.getRandom().nextInt(10) != 0) {
            return false;
        }
        flower = findFlower();
        return flower != null;
    }

    @Override
    public boolean canContinueToUse() {
        return flower != null && moth.getTarget() == null && hoverTicks < hoverFor
                && moth.level().getBlockState(flower).is(BlockTags.FLOWERS);
    }

    @Override
    public void start() {
        hoverTicks = 0;
        hoverFor = 60 + moth.getRandom().nextInt(60);
        moth.getNavigation().moveTo(flower.getX() + 0.5, flower.getY() + 0.9, flower.getZ() + 0.5, 1.0);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        double dx = flower.getX() + 0.5 - moth.getX();
        double dy = flower.getY() + 0.9 - moth.getY();
        double dz = flower.getZ() + 0.5 - moth.getZ();
        if (dx * dx + dy * dy + dz * dz < 1.0) {
            hoverTicks++;
            moth.getNavigation().stop();
            moth.getMoveControl().setWantedPosition(flower.getX() + 0.5, flower.getY() + 0.9, flower.getZ() + 0.5, 0.4);
        } else if (moth.getNavigation().isDone()) {
            moth.getNavigation().moveTo(flower.getX() + 0.5, flower.getY() + 0.9, flower.getZ() + 0.5, 1.0);
            hoverTicks++;               // give up after a while if the flower cannot be reached
        }
    }

    @Override
    public void stop() {
        flower = null;
        readyAt = moth.tickCount + 200;
    }

    private BlockPos findFlower() {
        BlockPos origin = moth.blockPosition();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-RANGE, -5, -RANGE), origin.offset(RANGE, 3, RANGE))) {
            if (moth.level().getBlockState(pos).is(BlockTags.FLOWERS)) {
                double d = pos.distSqr(origin) + moth.getRandom().nextInt(16);
                if (d < bestDistance) {
                    bestDistance = d;
                    best = pos.immutable();
                }
            }
        }
        return best;
    }
}
