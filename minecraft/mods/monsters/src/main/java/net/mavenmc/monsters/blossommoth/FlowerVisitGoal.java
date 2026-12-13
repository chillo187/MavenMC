package net.mavenmc.monsters.blossommoth;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * Flying between flowers (sheet: "flies between flowers"): like the bee, the moth looks for a flower within 8 blocks,
 * flutters there calmly and hangs still just above it for 6 to 12 s, dusting pollen now and then (owner 2026-12-13:
 * slow, orderly, the moth stands still); then it leaves flowers alone for 20 s.
 */
final class FlowerVisitGoal extends Goal {
    static final int RANGE = 8;
    static final double ABOVE = 0.75;
    static final int COOLDOWN = 400;
    private final BlossomMoth moth;
    private BlockPos flower;
    private int hoverTicks;
    private int hoverFor;
    private int travelTicks;
    private int readyAt = 100;
    private float hoverYaw;

    FlowerVisitGoal(BlossomMoth moth) {
        this.moth = moth;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (moth.getTarget() != null || moth.tickCount < readyAt || moth.getRandom().nextInt(40) != 0) {
            return false;
        }
        flower = findFlower();
        return flower != null;
    }

    @Override
    public boolean canContinueToUse() {
        return flower != null && moth.getTarget() == null && hoverTicks < hoverFor && travelTicks < 400
                && moth.level().getBlockState(flower).is(BlockTags.FLOWERS);
    }

    @Override
    public void start() {
        hoverTicks = 0;
        travelTicks = 0;
        hoverFor = 120 + moth.getRandom().nextInt(120);
        moth.getNavigation().moveTo(flower.getX() + 0.5, flower.getY() + ABOVE, flower.getZ() + 0.5, 0.8);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        double x = flower.getX() + 0.5;
        double y = flower.getY() + ABOVE;
        double z = flower.getZ() + 0.5;
        double dx = x - moth.getX();
        double dy = y - moth.getY();
        double dz = z - moth.getZ();
        if (hoverTicks == 0 && dx * dx + dy * dy + dz * dz > 0.6 * 0.6) {
            travelTicks++;
            if (moth.getNavigation().isDone()) {
                if (dx * dx + dy * dy + dz * dz < 2.5 * 2.5) {
                    moth.getMoveControl().setWantedPosition(x, y, z, 0.5);      // the last bit, gently
                } else {
                    moth.getNavigation().moveTo(x, y, z, 0.8);
                }
            }
            return;
        }
        // At the flower: hang still above it, facing the way it came, and dust pollen now and then.
        if (hoverTicks == 0) {
            moth.getNavigation().stop();
            hoverYaw = moth.getYRot();
        }
        hoverTicks++;
        moth.setDeltaMovement(moth.getDeltaMovement().scale(0.6).add(dx * 0.02, dy * 0.02, dz * 0.02));
        moth.setYRot(hoverYaw);
        moth.setYBodyRot(hoverYaw);
        moth.setYHeadRot(hoverYaw);
        moth.getLookControl().setLookAt(x, flower.getY() + 0.2, z);
        if (hoverTicks % 20 == 0 && moth.level() instanceof ServerLevel level) {
            level.sendParticles(BlossomMoth.pollen(0.6F), x, flower.getY() + 0.5, z, 2, 0.15, 0.1, 0.15, 0.0);
        }
    }

    @Override
    public void stop() {
        flower = null;
        readyAt = moth.tickCount + COOLDOWN;
    }

    private BlockPos findFlower() {
        BlockPos origin = moth.blockPosition();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-RANGE, -4, -RANGE), origin.offset(RANGE, 2, RANGE))) {
            if (moth.level().getBlockState(pos).is(BlockTags.FLOWERS)
                    && moth.level().getBlockState(pos.above()).isAir()) {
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
