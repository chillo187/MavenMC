package net.mavenmc.monsters.forestspider;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * The Forest Spider (working name; owner concept sheet "Waldspinne" 2026-12-13): a vanilla spider of dirt and grass.
 * Everything a vanilla spider does it does too - it is one (climbs walls, neutral in daylight, leaps, bites, same
 * values and sounds). Owner: in addition every 10 s it shoots a spider thread at its target, with a skeleton's reach,
 * but only when the target is at least 4 blocks away ({@link ThreadShotGoal}). The thread hurts a little and slows
 * (Slowness II, 3 s); its bite does not (owner 2026-12-13: only the thread slows).
 * <p>Owner 2026-12-13: it runs after its target instead of leaping at it (the vanilla spider's leap goal is left out),
 * and it walks up walls - the renderer turns it upright against the wall while it climbs (see
 * {@link #climbAmount(float)}).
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

    private float climb;
    private float climbBefore;

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.removeAllGoals(goal -> goal instanceof LeapAtTargetGoal);   // runs, does not leap
        goalSelector.addGoal(2, new ThreadShotGoal(this));
    }

    /** How far it is turned upright against a wall it climbs (0 level, 1 upright), between ticks. */
    public float climbAmount(float partialTicks) {
        return climbBefore + (climb - climbBefore) * partialTicks;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            idleAnimationState.startIfStopped(tickCount);
            climbBefore = climb;
            boolean upTheWall = isClimbing() && !onGround();         // climbing flag: synced by the vanilla spider
            climb = upTheWall ? Math.min(1.0F, climb + 0.2F) : Math.max(0.0F, climb - 0.2F);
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
        double arc = Math.sqrt(dx * dx + dz * dz) * 0.06;     // a flat shot: the thread is light and fast
        thread.shoot(dx, dy + arc, dz, 1.6F, 1.5F);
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
