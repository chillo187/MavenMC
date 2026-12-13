package net.mavenmc.monsters.magmabeetle;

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
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Magma Beetle (owner concept sheet "Magmakaefer" 2026-12-13): a beetle under a dome of cracked, glowing rock.
 * Owner: a bit smaller, very nimble and annoying, and it can climb - walls like the vanilla spider (same navigation
 * and climbing rule). Only the sheet's normal attack (owner): a bite with its mandibles.
 * Values: 14 health, armour 4, bite 4, faster than a spider.
 */
public class MagmaBeetle extends Monster {
    /** Entity event: a bite (animation and sparks on the client). */
    public static final byte EVENT_BITE = 4;

    private static final EntityDataAccessor<Boolean> DATA_CLIMBING = SynchedEntityData.defineId(MagmaBeetle.class,
            EntityDataSerializers.BOOLEAN);

    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState biteAnimationState = new AnimationState();

    public MagmaBeetle(EntityType<? extends MagmaBeetle> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 14.0)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.36)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** Like the spider: paths may lead up walls. */
    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WallClimberNavigation(this, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CLIMBING, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            idleAnimationState.startIfStopped(tickCount);
            RandomSource random = getRandom();
            if (random.nextInt(24) == 0) {
                level().addParticle(ParticleTypes.SMALL_FLAME, getX() + random.nextGaussian() * 0.25, getY() + 1.0,
                        getZ() + random.nextGaussian() * 0.25, 0.0, 0.02, 0.0);
            }
            return;
        }
        // Like the spider: whenever the beetle runs into a wall it climbs it.
        setClimbing(horizontalCollision);
    }

    @Override
    public boolean onClimbable() {
        return isClimbing();
    }

    public boolean isClimbing() {
        return entityData.get(DATA_CLIMBING);
    }

    public void setClimbing(boolean climbing) {
        entityData.set(DATA_CLIMBING, climbing);
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        level.broadcastEntityEvent(this, EVENT_BITE);
        playSound(SoundEvents.SPIDER_STEP, 1.0F, 0.6F);
        return super.doHurtTarget(level, target);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_BITE) {
            biteAnimationState.start(tickCount);
            RandomSource random = getRandom();
            float yaw = yBodyRot * Mth.DEG_TO_RAD;
            for (int i = 0; i < 4; i++) {
                level().addParticle(ParticleTypes.SMALL_FLAME, getX() - Mth.sin(yaw) * 0.8, getY() + 0.3,
                        getZ() + Mth.cos(yaw) * 0.8, random.nextGaussian() * 0.03, 0.03, random.nextGaussian() * 0.03);
            }
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SPIDER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.SPIDER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SPIDER_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.SPIDER_STEP, 0.15F, 1.4F);
    }

    /** Spider voice, higher: a smaller, harder thing. */
    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 1.4F;
    }
}
