package net.mavenmc.monsters.forestspider;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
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
import net.minecraft.world.phys.Vec3;

/**
 * The Forest Spider (working name; owner concept sheet "Waldspinne" 2026-12-13): a vanilla spider of dirt and grass.
 * Everything a vanilla spider does it does too - it is one (climbs walls, neutral in daylight, leaps, bites, same
 * values and sounds). Owner: in addition every 10 s it shoots a spider thread at its target, with a skeleton's reach,
 * but only when the target is at least 4 blocks away ({@link ThreadShotGoal}). The thread hurts a little and slows
 * (Slowness II, 3 s); its bite does not (owner 2026-12-13: only the thread slows).
 * <p>Owner 2026-12-13: it runs after its target instead of leaping at it (the vanilla spider's leap goal is left out),
 * and it walks up walls - the renderer turns it upright against the wall while it climbs (see
 * {@link #climbAmount(float)}). Wandering, it no longer climbs every wall it bumps into: now and then it climbs a wall
 * or trunk part of the way, waits there and climbs down again, about a fifth of its time ({@link WallRestGoal});
 * only while it hunts does it climb like the vanilla spider.
 * <p>Abseiling (owner 2026-12-13): whenever it loses its hold and falls, it lets itself down slowly on a thread of
 * silk instead of falling - no fall damage. The thread is drawn from its back up to where it hangs from.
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

    private static final EntityDataAccessor<Float> DATA_THREAD = SynchedEntityData.defineId(ForestSpider.class,
            EntityDataSerializers.FLOAT);
    /** No thread out. */
    public static final float NO_THREAD = Float.NaN;
    /** Abseiling sinks this fast at most (blocks per tick). */
    public static final double ABSEIL_SPEED = 0.12;
    /** The thread leaves the spider this high above its feet (its spinnerets, blocks). */
    public static final double SPINNERET_HEIGHT = 16.5 / 16.0;

    private float climb;
    private float climbBefore;
    private boolean climbMoving;
    /** On a wall under its own control (climbing up, waiting, climbing down): see {@link WallRestGoal}. */
    boolean onWallRest;

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.removeAllGoals(goal -> goal instanceof LeapAtTargetGoal);   // runs, does not leap
        goalSelector.addGoal(2, new ThreadShotGoal(this));
        goalSelector.addGoal(4, new WallRestGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_THREAD, NO_THREAD);
    }

    /** Height the abseiling thread hangs from, or {@link #NO_THREAD}. */
    public float threadAnchor() {
        return entityData.get(DATA_THREAD);
    }

    public boolean isAbseiling() {
        return !Float.isNaN(threadAnchor());
    }

    /** Whether it moves up or down a wall right now (its legs walk; still on the wall they rest). */
    public boolean isClimbMoving() {
        return climbMoving;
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
            climbMoving = Math.abs(getY() - yo) > 0.004;
            return;
        }
        // The vanilla spider climbs whatever wall it touches; this one only on its wall rest and while it hunts.
        if (onWallRest) {
            setClimbing(true);
        } else if (getTarget() == null) {
            setClimbing(false);
        }
        tickAbseil();
    }

    /** Falling without a hold: it lets itself down on a thread instead (no fall damage). */
    private void tickAbseil() {
        if (!isAbseiling()) {
            if (!onGround() && !isInWater() && !isClimbing() && !isPassenger() && getDeltaMovement().y < -0.2
                    && fallDistance > 1.0) {
                entityData.set(DATA_THREAD, (float) (getY() + fallDistance + SPINNERET_HEIGHT));
                playSound(SoundEvents.SPIDER_STEP, 0.4F, 1.8F);
            }
            return;
        }
        if (onGround() || isInWater() || isClimbing() || threadAnchor() - getY() > 32.0) {
            entityData.set(DATA_THREAD, NO_THREAD);
            return;
        }
        Vec3 v = getDeltaMovement();
        setDeltaMovement(v.x * 0.6, Math.max(v.y, -ABSEIL_SPEED), v.z * 0.6);
        resetFallDistance();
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
