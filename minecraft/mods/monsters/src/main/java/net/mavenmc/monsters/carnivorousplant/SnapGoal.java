package net.mavenmc.monsters.carnivorousplant;

import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * The Carnivorous Plant's only attack (owner 2026-12-13: it rears back to snap, with a little reach): when its prey
 * is within reach it rears back and opens its jaw (0.5 s), whips forward on its stretching stem and bites at 0.65 s -
 * if the prey is still within reach - then draws back; it can snap again 1 s after that.
 */
public class SnapGoal extends Goal {
    /** Ticks of the snap animation (1.4 s) and of the bite in it (0.65 s, when the head is furthest out). */
    static final int LENGTH = 28;
    static final int BITE = 13;
    static final int COOLDOWN = 20;

    private final CarnivorousPlant plant;
    private int ticks;
    private int cooldown;

    public SnapGoal(CarnivorousPlant plant) {
        this.plant = plant;
        setFlags(EnumSet.of(Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (cooldown > 0) {
            cooldown--;
            return false;
        }
        LivingEntity target = plant.getTarget();
        return target != null && target.isAlive() && plant.canReach(target, 0.0);
    }

    @Override
    public boolean canContinueToUse() {
        return ticks < LENGTH;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ticks = 0;
        plant.startSnap();
    }

    @Override
    public void tick() {
        ticks++;
        LivingEntity target = plant.getTarget();
        if (target != null && ticks < BITE) {
            plant.getLookControl().setLookAt(target, 30.0F, 30.0F);
        }
        if (ticks == BITE && target != null && target.isAlive() && plant.canReach(target, 0.5)
                && plant.level() instanceof ServerLevel level) {
            plant.doHurtTarget(level, target);
        }
    }

    @Override
    public void stop() {
        cooldown = COOLDOWN;
    }
}
