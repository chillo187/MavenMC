package net.mavenmc.monsters.foreststag;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The Forest Stag (working name; owner concept sheet "Waldhirsch" 2026-12-13): a big stag with moss on its back and
 * in its antlers. After the sheet:
 * <ul>
 * <li>neutral, lives in small groups and grazes on meadows - it keeps near the other stags around it
 * ({@link StayWithHerdGoal}) and lowers its head to graze now and then ({@link GrazeGoal});</li>
 * <li>attack when provoked: a ram with the antlers - it stamps, lowers the antlers and charges like the vanilla goat
 * ({@link RamGoal}); whoever hurts one makes the stags around it fight back too (like wolves and bees);</li>
 * <li>special: it rears up and stomps the ground, knocking back enemies close to it ({@link StompGoal});</li>
 * <li>effects: grass and leaf particles when it moves and when it stomps.</li>
 * </ul>
 * Values: 24 health, ram 6, stomp 3, sturdy (knockback resistance 0.4). Anger lasts 30 s.
 * <p>Female variant (owner 2026-12-13): very short antlers and a little smaller (90 %). Half of the stags are female,
 * chosen at random when one is created and saved with it (like the Mud Blaze's flower); same behaviour.
 */
public class ForestStag extends PathfinderMob {
    public static final int ANGER_TICKS = 600;
    public static final byte EVENT_GRAZE = 10;
    public static final byte EVENT_GRAZE_END = 11;
    public static final byte EVENT_STOMP = 4;
    public static final byte EVENT_RAM_HIT = 5;
    public static final double STOMP_RADIUS = 3.5;
    public static final float STOMP_DAMAGE = 3.0F;

    /** Size of the female against the male. */
    public static final float FEMALE_SCALE = 0.9F;

    private static final EntityDataAccessor<Boolean> DATA_FEMALE = SynchedEntityData.defineId(ForestStag.class,
            EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_CHARGING = SynchedEntityData.defineId(ForestStag.class,
            EntityDataSerializers.BOOLEAN);

    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState grazeAnimationState = new AnimationState();
    public final AnimationState stompAnimationState = new AnimationState();
    public final AnimationState ramAnimationState = new AnimationState();
    private int angerUntil;

    public ForestStag(EntityType<? extends ForestStag> type, Level level) {
        super(type, level);
        if (!level.isClientSide()) {
            setFemale(getRandom().nextBoolean());
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.5)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new StompGoal(this));
        goalSelector.addGoal(2, new RamGoal(this));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.3, true));
        goalSelector.addGoal(4, new StayWithHerdGoal(this));
        goalSelector.addGoal(5, new GrazeGoal(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        // Neutral: only whoever hurts it becomes its target, and it calls the stags around it.
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CHARGING, false);
        builder.define(DATA_FEMALE, false);
    }

    public boolean isFemale() {
        return entityData.get(DATA_FEMALE);
    }

    public void setFemale(boolean female) {
        entityData.set(DATA_FEMALE, female);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (DATA_FEMALE.equals(accessor)) {
            refreshDimensions();
        }
    }

    /** The female is a little smaller, her hitbox too. */
    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        EntityDimensions full = super.getDefaultDimensions(pose);
        return isFemale() ? full.scale(FEMALE_SCALE) : full;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("Female", isFemale() ? 1 : 0);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setFemale(input.getIntOr("Female", 0) == 1);
    }

    /** Whether it is charging with lowered antlers (the model holds the ram pose). */
    public boolean isCharging() {
        return entityData.get(DATA_CHARGING);
    }

    public void setCharging(boolean charging) {
        entityData.set(DATA_CHARGING, charging);
    }

    /** Anger lasts {@link #ANGER_TICKS} ticks from the moment it gets a new target, then it calms down. */
    @Override
    public void setTarget(LivingEntity target) {
        if (target != null && target != getTarget()) {
            angerUntil = tickCount + ANGER_TICKS;
        }
        super.setTarget(target);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            idleAnimationState.startIfStopped(tickCount);
            double speed = getDeltaMovement().horizontalDistanceSqr();
            if (onGround() && speed > 0.0008 && getRandom().nextInt(isCharging() ? 1 : 4) == 0) {
                groundParticles(1, 0.4);
            }
            return;
        }
        if (getTarget() != null && tickCount > angerUntil) {
            setTarget(null);
        }
    }

    /** Grass bits and leaves at its hooves. */
    void groundParticles(int count, double spread) {
        RandomSource random = getRandom();
        BlockParticleOption grass = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SHORT_GRASS.defaultBlockState());
        BlockParticleOption leaves = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_LEAVES.defaultBlockState());
        for (int i = 0; i < count; i++) {
            level().addParticle(random.nextInt(3) == 0 ? leaves : grass, getX() + random.nextGaussian() * spread,
                    getY() + 0.1, getZ() + random.nextGaussian() * spread, random.nextGaussian() * 0.05, 0.12,
                    random.nextGaussian() * 0.05);
        }
    }

    /** The stomp: everything living close to it (except stags) is hurt and thrown back. */
    public void stomp(ServerLevel level) {
        playSound(SoundEvents.MACE_SMASH_GROUND, 1.0F, 0.8F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SHORT_GRASS.defaultBlockState()),
                getX(), getY() + 0.1, getZ(), 40, STOMP_RADIUS * 0.4, 0.1, STOMP_RADIUS * 0.4, 0.15);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_LEAVES.defaultBlockState()),
                getX(), getY() + 0.3, getZ(), 16, STOMP_RADIUS * 0.4, 0.2, STOMP_RADIUS * 0.4, 0.1);
        List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(STOMP_RADIUS,
                1.0, STOMP_RADIUS), e -> e != this && e.isAlive() && !(e instanceof ForestStag)
                && distanceToSqr(e) <= STOMP_RADIUS * STOMP_RADIUS && !(e instanceof Player p && p.isSpectator()));
        DamageSource source = damageSources().mobAttack(this);
        for (LivingEntity e : near) {
            if (e.hurtServer(level, source, STOMP_DAMAGE)) {
                shove(e, 1.2, e.getX() - getX(), e.getZ() - getZ(), 0.4);
            }
        }
    }

    /** The ram hit: damage plus a strong push in the direction of the charge. */
    void ramHit(ServerLevel level, LivingEntity target) {
        level.broadcastEntityEvent(this, EVENT_RAM_HIT);
        playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.0F, 0.8F);
        if (doHurtTarget(level, target)) {
            float yaw = getYRot() * Mth.DEG_TO_RAD;
            shove(target, 1.6, -Mth.sin(yaw), Mth.cos(yaw), 0.35);
        }
    }

    /** Throws an entity in a direction (weakened by its knockback resistance, like vanilla knockback). */
    static void shove(LivingEntity e, double strength, double dirX, double dirZ, double up) {
        double keep = 1.0 - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        double length = Math.sqrt(dirX * dirX + dirZ * dirZ);
        if (keep <= 0.0 || length < 1.0E-4) {
            return;
        }
        double k = strength * keep / length;
        e.setDeltaMovement(e.getDeltaMovement().scale(0.5).add(dirX * k, up * keep, dirZ * k));
        e.needsSync = true;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_GRAZE) {
            grazeAnimationState.start(tickCount);
        } else if (id == EVENT_GRAZE_END) {
            grazeAnimationState.stop();
        } else if (id == EVENT_STOMP) {
            stompAnimationState.start(tickCount);
        } else if (id == EVENT_RAM_HIT) {
            ramAnimationState.start(tickCount);
            groundParticles(10, 0.5);
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public int getMaxHeadXRot() {
        return 30;
    }

    // ------------------------------------------------------------------ sounds (horse family, deeper)

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.HORSE_BREATHE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.HORSE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.HORSE_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.HORSE_STEP, 0.25F, 1.1F);
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.8F;
    }
}
