package net.mavenmc.monsters.ashguardian;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Ash Guardian (owner concept sheet "Aschewaechter" 2026-12-13): a broad basalt golem with lava veins and lava
 * crystals. Owner: slow and sluggish, but it hits very hard and takes a lot. Hostile like every True Monster.
 * <ul>
 * <li>Heavy strike ("arm slam / heavy strike"): when the target is in reach the right fist goes up and comes down
 * half a second later - only then the blow lands, and only if the target is still in reach. Slow enough to dodge.</li>
 * <li>Ash shockwave ("ash shockwave / fire ring"): both fists hit the ground; everything within
 * {@link #SHOCKWAVE_RADIUS} blocks is hurt, set on fire and thrown back. Never sets blocks on fire.</li>
 * </ul>
 * Values: 100 health, armour 12, strike 16, shockwave 10, no knockback taken.
 */
public class AshGuardian extends Monster {
    /** Heavy strike: 20 ticks of animation, the blow lands at tick 9, then 20 ticks until the next one may start. */
    public static final int STRIKE_TICKS = 20;
    public static final int STRIKE_HIT_TICK = 9;
    public static final int STRIKE_COOLDOWN_TICKS = 40;
    /** How far the target may have moved away when the fist comes down (blocks between the hitboxes). */
    public static final double STRIKE_REACH = 2.0;
    /** Ash shockwave: 30 ticks of animation, the fists hit the ground at tick 15. */
    public static final int SHOCKWAVE_TICKS = 30;
    public static final int SHOCKWAVE_IMPACT_TICK = 15;
    public static final int SHOCKWAVE_COOLDOWN_TICKS = 200;
    public static final double SHOCKWAVE_RADIUS = 4.5;
    public static final float SHOCKWAVE_DAMAGE = 10.0F;
    public static final float SHOCKWAVE_FIRE_SECONDS = 4.0F;
    /** Entity event: a heavy strike starts (animation on the client). */
    public static final byte EVENT_STRIKE = 4;

    private static final EntityDataAccessor<Boolean> DATA_SHOCKWAVE = SynchedEntityData.defineId(AshGuardian.class,
            EntityDataSerializers.BOOLEAN);

    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState strikeAnimationState = new AnimationState();
    public final AnimationState shockwaveAnimationState = new AnimationState();
    private int strikeTicks = -1;
    private int strikeCooldown;
    private Entity strikeTarget;
    private int shockwaveTicks;
    private int shockwaveCooldown;

    public AshGuardian(EntityType<? extends AshGuardian> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 100.0)
                .add(Attributes.ATTACK_DAMAGE, 16.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.5)
                .add(Attributes.ARMOR, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.17)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 24.0)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new ShockwaveGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SHOCKWAVE, false);
    }

    public boolean isShockwaving() {
        return entityData.get(DATA_SHOCKWAVE);
    }

    /** Ticks since the current shockwave started (0 when there is none). */
    public int shockwaveTicks() {
        return shockwaveTicks;
    }

    public boolean canShockwave() {
        return shockwaveCooldown <= 0 && !isShockwaving() && !isStriking();
    }

    public void startShockwave() {
        shockwaveTicks = 0;
        entityData.set(DATA_SHOCKWAVE, true);
        playSound(SoundEvents.RAVAGER_ROAR, 1.2F, 0.6F);
    }

    public void stopShockwave() {
        entityData.set(DATA_SHOCKWAVE, false);
        shockwaveTicks = 0;
        shockwaveCooldown = SHOCKWAVE_COOLDOWN_TICKS;
    }

    public boolean isStriking() {
        return strikeTicks >= 0;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_SHOCKWAVE.equals(key)) {
            if (isShockwaving()) {
                shockwaveTicks = 0;
                shockwaveAnimationState.start(tickCount);
            } else {
                shockwaveAnimationState.stop();
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        shockwaveTicks = isShockwaving() ? shockwaveTicks + 1 : 0;
        if (level().isClientSide()) {
            idleAnimationState.startIfStopped(tickCount);
            clientParticles();
            return;
        }
        if (strikeCooldown > 0) {
            strikeCooldown--;
        }
        if (shockwaveCooldown > 0) {
            shockwaveCooldown--;
        }
        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (strikeTicks >= 0) {
            strikeTicks++;
            if (strikeTicks == STRIKE_HIT_TICK) {
                landStrike(serverLevel);
            }
            if (strikeTicks >= STRIKE_TICKS) {
                strikeTicks = -1;
                strikeTarget = null;
            }
        }
        if (isShockwaving() && shockwaveTicks == SHOCKWAVE_IMPACT_TICK) {
            shockwaveImpact(serverLevel);
        }
    }

    /**
     * The melee goal asks for a hit as soon as the target is in reach. The Ash Guardian only starts its strike then;
     * the blow lands {@link #STRIKE_HIT_TICK} ticks later in {@link #landStrike}.
     */
    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        return startStrike(level, target);
    }

    public boolean startStrike(ServerLevel level, Entity target) {
        if (isStriking() || strikeCooldown > 0 || isShockwaving()) {
            return false;
        }
        strikeTicks = 0;
        strikeTarget = target;
        strikeCooldown = STRIKE_COOLDOWN_TICKS;
        level.broadcastEntityEvent(this, EVENT_STRIKE);
        playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.0F, 0.6F);
        return true;
    }

    /** The fist comes down: the blow lands if the target is still alive and in reach. */
    public boolean landStrike(ServerLevel level) {
        Entity target = strikeTarget;
        playSound(SoundEvents.IRON_GOLEM_STEP, 1.6F, 0.5F);
        if (target == null || !target.isAlive()
                || !getBoundingBox().inflate(STRIKE_REACH, 1.0, STRIKE_REACH).intersects(target.getBoundingBox())) {
            return false;
        }
        boolean hit = super.doHurtTarget(level, target);
        if (hit) {
            level.sendParticles(ParticleTypes.LAVA, target.getX(), target.getY(0.5), target.getZ(), 6, 0.2, 0.2, 0.2, 0.0);
            level.sendParticles(ParticleTypes.ASH, target.getX(), target.getY(0.5), target.getZ(), 20, 0.4, 0.4, 0.4, 0.0);
        }
        return hit;
    }

    /**
     * The fists hit the ground: every living entity within {@link #SHOCKWAVE_RADIUS} blocks (and about the golem's
     * own height) is hurt, set on fire and thrown back; a ring of flames and ash runs outwards. No blocks burn.
     */
    public void shockwaveImpact(ServerLevel level) {
        playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.6F, 0.4F);
        playSound(SoundEvents.BLAZE_SHOOT, 1.4F, 0.5F);
        DamageSource source = damageSources().mobAttack(this);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().inflate(SHOCKWAVE_RADIUS, 0.5, SHOCKWAVE_RADIUS),
                entity -> entity != this && entity.isAlive() && !(entity instanceof AshGuardian))) {
            double dx = target.getX() - getX();
            double dz = target.getZ() - getZ();
            double distance = Math.sqrt(dx * dx + dz * dz);
            if (distance > SHOCKWAVE_RADIUS || !target.hurtServer(level, source, SHOCKWAVE_DAMAGE)) {
                continue;
            }
            target.igniteForSeconds(SHOCKWAVE_FIRE_SECONDS);
            double push = 1.1 * Math.max(0.0, 1.0 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
            if (distance > 1.0E-4 && push > 0.0) {
                target.push(dx / distance * push, 0.35 * push, dz / distance * push);
            }
        }
        // Count 0: the "spread" is the direction and the last value the speed, so the flames run outwards as a ring.
        for (int i = 0; i < 48; i++) {
            double angle = Math.PI * 2.0 * i / 48.0;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            level.sendParticles(ParticleTypes.FLAME, getX() + cos * 1.3, getY() + 0.15, getZ() + sin * 1.3, 0,
                    cos, 0.02, sin, 0.32);
            if (i % 2 == 0) {
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX() + cos * 1.6, getY() + 0.2,
                        getZ() + sin * 1.6, 0, cos, 0.15, sin, 0.12);
            }
        }
        level.sendParticles(ParticleTypes.ASH, getX(), getY() + 0.6, getZ(), 160, SHOCKWAVE_RADIUS * 0.5, 0.5,
                SHOCKWAVE_RADIUS * 0.5, 0.0);
        level.sendParticles(ParticleTypes.LAVA, getX(), getY() + 0.3, getZ(), 14, 1.2, 0.1, 1.2, 0.0);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_STRIKE) {
            strikeAnimationState.start(tickCount);
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** Concept: "breathing, embers" - ash drifts around the golem, an ember rises from the crystals now and then. */
    private void clientParticles() {
        RandomSource random = getRandom();
        if (random.nextInt(4) == 0) {
            level().addParticle(ParticleTypes.ASH, getX() + random.nextGaussian() * 0.7, getY() + 0.4
                    + random.nextDouble() * 2.2, getZ() + random.nextGaussian() * 0.7, 0.0, 0.0, 0.0);
        }
        if (random.nextInt(16) == 0) {
            float yaw = yBodyRot * Mth.DEG_TO_RAD;
            level().addParticle(random.nextBoolean() ? ParticleTypes.FLAME : ParticleTypes.SMALL_FLAME,
                    getX() + Mth.sin(yaw) * 0.2 + random.nextGaussian() * 0.25, getY() + 2.3,
                    getZ() - Mth.cos(yaw) * 0.2 + random.nextGaussian() * 0.25, 0.0, 0.03, 0.0);
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.IRON_GOLEM_STEP, 1.0F, 0.7F);
    }

    /** Iron golem voice, deeper: a bigger, heavier thing. */
    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.7F;
    }
}
