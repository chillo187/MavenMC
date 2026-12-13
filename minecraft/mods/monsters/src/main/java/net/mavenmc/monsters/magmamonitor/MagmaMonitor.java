package net.mavenmc.monsters.magmamonitor;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Magma Monitor (working name; owner concept sheet "Feuerwaran" 2026-12-12): a basalt lizard with glowing lava
 * cracks. Hostile (owner decision 2026-12-13): it hunts every player it sees and also whoever hurts it – with a bite
 * (ember particles) and a short-range fire breath (flames, sets targets on fire, never sets blocks on fire). Values as recommended to the
 * owner (2026-12-12): 40 health, bite 7, armour 6, breath every ~8 s for 2.5 s, 5 blocks, 5 s burning.
 */
public class MagmaMonitor extends Monster {
    /** Whole breath animation: 0.5 s wind-up (head up, mouth opens) and 2.5 s of fire. */
    public static final int BREATH_TICKS = 60;
    public static final int BREATH_WINDUP_TICKS = 10;
    public static final int BREATH_DAMAGE_INTERVAL = 10;
    public static final float BREATH_DAMAGE = 2.0F;
    public static final float BREATH_FIRE_SECONDS = 5.0F;
    public static final double BREATH_RANGE = 5.0;
    public static final double BREATH_MIN_DISTANCE = 2.2;
    public static final double BREATH_COS_HALF_ANGLE = Math.cos(Math.toRadians(30.0));
    public static final int BREATH_COOLDOWN_TICKS = 160;
    /** Mouth position relative to the feet: 1.5 blocks in front (snout tip at 23.4 px), 0.65 blocks high. */
    public static final double MOUTH_FORWARD = 1.5;
    public static final double MOUTH_HEIGHT = 0.65;
    /** Entity event: a bite (starts the attack animation and the ember burst on the client). */
    public static final byte EVENT_BITE = 4;

    private static final EntityDataAccessor<Boolean> DATA_BREATHING = SynchedEntityData.defineId(MagmaMonitor.class,
            EntityDataSerializers.BOOLEAN);

    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState attackAnimationState = new AnimationState();
    public final AnimationState breathAnimationState = new AnimationState();
    private int breathTicks;
    private int breathCooldown;

    public MagmaMonitor(EntityType<? extends MagmaMonitor> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
                .add(Attributes.FOLLOW_RANGE, 20.0)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new FireBreathGoal(this));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.15, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        // Always aggressive (owner 2026-12-13): fights back when hurt and hunts players it can see.
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BREATHING, false);
    }

    public boolean isBreathingFire() {
        return entityData.get(DATA_BREATHING);
    }

    /** Ticks since the current breath started (0 when not breathing). */
    public int breathTicks() {
        return breathTicks;
    }

    public boolean canBreatheFire() {
        return breathCooldown <= 0 && !isBreathingFire();
    }

    public void startFireBreath() {
        breathTicks = 0;
        entityData.set(DATA_BREATHING, true);
    }

    public void stopFireBreath() {
        entityData.set(DATA_BREATHING, false);
        breathTicks = 0;
        breathCooldown = BREATH_COOLDOWN_TICKS;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_BREATHING.equals(key)) {
            if (isBreathingFire()) {
                breathTicks = 0;
                breathAnimationState.start(tickCount);
            } else {
                breathAnimationState.stop();
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        breathTicks = isBreathingFire() ? breathTicks + 1 : 0;
        if (level().isClientSide()) {
            idleAnimationState.startIfStopped(tickCount);
            clientParticles();
            return;
        }
        if (breathCooldown > 0) {
            breathCooldown--;
        }
        if (isBreathingFire() && level() instanceof ServerLevel serverLevel) {
            if (breathTicks == BREATH_WINDUP_TICKS) {
                playSound(SoundEvents.BLAZE_SHOOT, 1.2F, 0.6F);
            }
            if (breathTicks > BREATH_WINDUP_TICKS && (breathTicks - BREATH_WINDUP_TICKS) % BREATH_DAMAGE_INTERVAL == 0) {
                playSound(SoundEvents.FIRE_AMBIENT, 1.5F, 0.8F + getRandom().nextFloat() * 0.3F);
                applyBreathDamage(serverLevel);
            }
        }
    }

    /** Point in front of the snout (head direction). */
    public Vec3 mouthPosition() {
        float yaw = getYHeadRot() * Mth.DEG_TO_RAD;
        return position().add(-Mth.sin(yaw) * MOUTH_FORWARD, MOUTH_HEIGHT, Mth.cos(yaw) * MOUTH_FORWARD);
    }

    /** Direction of the breath: where the head looks. */
    public Vec3 breathDirection() {
        return Entity.calculateViewVector(getXRot(), getYHeadRot());
    }

    /**
     * One damage pulse of the fire breath: every living entity in the cone (5 blocks, 60 degrees) that the monitor can
     * see takes fire damage and burns for 5 s. Never places fire blocks.
     */
    public void applyBreathDamage(ServerLevel level) {
        Vec3 mouth = mouthPosition();
        Vec3 direction = breathDirection();
        double[] origin = {mouth.x, mouth.y, mouth.z};
        double[] dir = {direction.x, direction.y, direction.z};
        DamageSource source = new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE)
                .getOrThrow(MagmaMonitors.FIRE_BREATH), this);
        AABB area = new AABB(mouth, mouth).inflate(BREATH_RANGE);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                entity -> entity != this && entity.isAlive() && !(entity instanceof MagmaMonitor))) {
            Vec3 centre = target.getBoundingBox().getCenter();
            if (BreathCone.contains(origin, dir, new double[] {centre.x, centre.y, centre.z}, BREATH_RANGE,
                    BREATH_COS_HALF_ANGLE) && hasLineOfSight(target) && target.hurtServer(level, source, BREATH_DAMAGE)) {
                target.igniteForSeconds(BREATH_FIRE_SECONDS);
            }
        }
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        level.broadcastEntityEvent(this, EVENT_BITE);
        playSound(SoundEvents.RAVAGER_ATTACK, 1.0F, 1.2F);
        return super.doHurtTarget(level, target);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_BITE) {
            attackAnimationState.start(tickCount);
            biteEmbers();
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** Concept: ember particles, especially when attacking. Vanilla particles, so shader packs style them. */
    private void biteEmbers() {
        RandomSource random = getRandom();
        Vec3 mouth = mouthPosition();
        for (int i = 0; i < 10; i++) {
            level().addParticle(i < 7 ? ParticleTypes.FLAME : ParticleTypes.LAVA,
                    mouth.x + random.nextGaussian() * 0.25, mouth.y + random.nextGaussian() * 0.2,
                    mouth.z + random.nextGaussian() * 0.25,
                    random.nextGaussian() * 0.04, 0.03 + random.nextDouble() * 0.05, random.nextGaussian() * 0.04);
        }
    }

    private void clientParticles() {
        RandomSource random = getRandom();
        if (isBreathingFire()) {
            Vec3 mouth = mouthPosition();
            if (breathTicks <= BREATH_WINDUP_TICKS) {
                // Wind-up: sparks and smoke gather at the open mouth.
                level().addParticle(random.nextBoolean() ? ParticleTypes.SMALL_FLAME : ParticleTypes.SMOKE,
                        mouth.x + random.nextGaussian() * 0.1, mouth.y, mouth.z + random.nextGaussian() * 0.1,
                        0.0, 0.02, 0.0);
                return;
            }
            Vec3 direction = breathDirection();
            for (int i = 0; i < 7; i++) {
                double speed = 0.32 + random.nextDouble() * 0.22;
                Vec3 velocity = direction.add(random.nextGaussian() * 0.13, random.nextGaussian() * 0.08,
                        random.nextGaussian() * 0.13).normalize().scale(speed);
                level().addParticle(i == 0 ? ParticleTypes.SMOKE : ParticleTypes.FLAME, mouth.x, mouth.y, mouth.z,
                        velocity.x, velocity.y, velocity.z);
            }
            if (random.nextInt(3) == 0) {
                level().addParticle(ParticleTypes.LAVA, mouth.x, mouth.y, mouth.z, 0.0, 0.0, 0.0);
            }
            return;
        }
        // Idle: a wisp of smoke from the nostrils now and then, and a rare lava pop from the cracks on the back.
        if (random.nextInt(14) == 0) {
            Vec3 mouth = mouthPosition();
            level().addParticle(ParticleTypes.SMOKE, mouth.x, mouth.y + 0.15, mouth.z, 0.0, 0.03, 0.0);
        }
        if (random.nextInt(45) == 0) {
            level().addParticle(ParticleTypes.LAVA, getX() + random.nextGaussian() * 0.3, getY() + 1.05,
                    getZ() + random.nextGaussian() * 0.5, 0.0, 0.0, 0.0);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.RAVAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RAVAGER_DEATH;
    }

    /** Vanilla ravager voice, higher: a smaller, hissing beast. */
    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 1.3F;
    }

    @Override
    protected float getSoundVolume() {
        return 0.8F;
    }
}
