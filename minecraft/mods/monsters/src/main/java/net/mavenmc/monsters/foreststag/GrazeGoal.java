package net.mavenmc.monsters.foreststag;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Blocks;

/**
 * Grazing (sheet: "grazes on meadows"): standing on grass and without a target, the stag now and then lowers its head
 * for 3 s and nibbles, like the vanilla sheep (same entity event and timing idea). Unlike the sheep it leaves the
 * grass as it is.
 */
final class GrazeGoal extends Goal {
    static final int DURATION = 60;
    private final ForestStag stag;
    private int ticks;

    GrazeGoal(ForestStag stag) {
        this.stag = stag;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (stag.getTarget() != null || !stag.onGround() || stag.getRandom().nextInt(300) != 0) {
            return false;
        }
        BlockPos below = stag.blockPosition().below();
        return stag.level().getBlockState(below).is(Blocks.GRASS_BLOCK)
                || stag.level().getBlockState(stag.blockPosition()).is(Blocks.SHORT_GRASS);
    }

    @Override
    public boolean canContinueToUse() {
        return ticks < DURATION && stag.getTarget() == null;
    }

    @Override
    public void start() {
        ticks = 0;
        stag.getNavigation().stop();
        stag.level().broadcastEntityEvent(stag, ForestStag.EVENT_GRAZE);
    }

    @Override
    public void stop() {
        if (stag.getTarget() != null) {
            stag.level().broadcastEntityEvent(stag, ForestStag.EVENT_GRAZE_END);
        }
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        ticks++;
        if (ticks > 20 && ticks % 10 == 0 && stag.level() instanceof ServerLevel level) {
            double yaw = Math.toRadians(stag.yBodyRot);
            double x = stag.getX() - Math.sin(yaw) * 1.1;
            double z = stag.getZ() + Math.cos(yaw) * 1.1;
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SHORT_GRASS.defaultBlockState()),
                    x, stag.getY() + 0.15, z, 4, 0.15, 0.05, 0.15, 0.05);
            stag.playSound(SoundEvents.GRASS_HIT, 0.5F, 1.0F);
        }
    }
}
