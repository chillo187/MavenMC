package net.mavenmc.monsters.forestspider;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * The Forest Spider (working name; owner concept sheet "Waldspinne" 2026-12-13): a vanilla spider of dirt and grass.
 * Everything a vanilla spider does it does too - it is one (climbs walls, neutral in daylight, leaps, bites, same
 * values and sounds). Owner: in addition every 10 s it shoots a spider thread at its target, with a skeleton's reach,
 * but only when the target is at least 4 blocks away ({@link ThreadShotGoal}). The thread hurts a little and slows
 * (Slowness II, 3 s).
 */
public class ForestSpider extends Spider {
    public static final byte EVENT_BITE = 4;
    public static final byte EVENT_SHOOT = 5;

    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState biteAnimationState = new AnimationState();
    public final AnimationState shootAnimationState = new AnimationState();

    public ForestSpider(EntityType<? extends ForestSpider> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new ThreadShotGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            idleAnimationState.startIfStopped(tickCount);
        }
    }

    /** Shoots a spider thread at the target. */
    public void shootThread(LivingEntity target) {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        SpiderThread thread = new SpiderThread(server, this, new ItemStack(Items.STRING));
        thread.setPos(getX(), getY(0.5) + 0.2, getZ());
        double dx = target.getX() - thread.getX();
        double dy = target.getY(0.5) - thread.getY();
        double dz = target.getZ() - thread.getZ();
        double arc = Math.sqrt(dx * dx + dz * dz) * 0.12;
        thread.shoot(dx, dy + arc, dz, 1.5F, 4.0F);
        server.addFreshEntity(thread);
        playSound(SoundEvents.LLAMA_SPIT, 1.0F, 1.4F);
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        level.broadcastEntityEvent(this, EVENT_BITE);
        return super.doHurtTarget(level, target);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_BITE) {
            biteAnimationState.start(tickCount);
        } else if (id == EVENT_SHOOT) {
            shootAnimationState.start(tickCount);
        } else {
            super.handleEntityEvent(id);
        }
    }
}
