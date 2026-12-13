package net.mavenmc.monsters.ghoststump;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Ghost Stump (working name; owner concept sheet "Geisterbaumstumpf" 2026-12-13). Owner: attributes and behaviour
 * of my own choosing, vanilla-friendly and fitting the other monsters. Own proposal:
 * <ul>
 * <li>by day it rests like an ordinary tree stump - it sits down (owner 2026-12-13), its eyes only glimmer, and it
 * leaves players alone unless they hurt it - then it wakes, stands up and keeps fighting whoever woke it until
 * they are dead, gone or more than 24 blocks away;</li>
 * <li>at night it wakes: its eyes glow, it wanders slowly and attacks players (like the vanilla spider's day and
 * night rule, the other way round for the day);</li>
 * <li>attack: a slow, heavy branch swing (5 damage, knockback);</li>
 * <li>special: root grip - every 12 s, with its target within 8 blocks, it raises both branches and slams them down;
 * roots burst from the ground under the target and hold it (Slowness III for 2 s). It never changes blocks;</li>
 * <li>it is wood: fire hurts it twice as much.</li>
 * </ul>
 * Values: 30 health, armour 4, branch swing 5, slow (0.2), sturdy (knockback resistance 0.6).
 * Only grass grows on its head (owner 2026-12-13: no flower).
 */
public class GhostStump extends Monster {
    public static final byte EVENT_SWING = 4;
    public static final byte EVENT_ROOTS = 5;

    private static final EntityDataAccessor<Boolean> DATA_AWAKE = SynchedEntityData.defineId(GhostStump.class,
            EntityDataSerializers.BOOLEAN);

    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState swingAnimationState = new AnimationState();
    public final AnimationState rootsAnimationState = new AnimationState();
    private float sit;
    private float sitBefore;
    /** Whoever woke it by day: it keeps fighting them (owner 2026-12-13) until they are gone, dead or far away. */
    private LivingEntity provokedBy;

    public GhostStump(EntityType<? extends GhostStump> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new RootGripGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false) {
            @Override
            public boolean canUse() {
                return isAwake() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return isAwake() && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6) {
            @Override
            public boolean canUse() {
                return isAwake() && super.canUse();
            }
        });
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F) {
            @Override
            public boolean canUse() {
                return isAwake() && super.canUse();
            }
        });
        goalSelector.addGoal(7, new RandomLookAroundGoal(this) {
            @Override
            public boolean canUse() {
                return isAwake() && super.canUse();
            }
        });
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true) {
            @Override
            public boolean canUse() {
                return level().isDarkOutside() && super.canUse();
            }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_AWAKE, false);
    }

    /** Awake at night, or when it fights; asleep (still, eyes only glimmering) by day. */
    public boolean isAwake() {
        return entityData.get(DATA_AWAKE);
    }

    public void setAwake(boolean awake) {
        entityData.set(DATA_AWAKE, awake);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            idleAnimationState.startIfStopped(tickCount);
            sitBefore = sit;
            sit = isAwake() ? Math.max(0.0F, sit - 0.1F) : Math.min(1.0F, sit + 0.05F);   // sits down slowly
            return;
        }
        if ((tickCount + getId()) % 20 == 0 && !isNoAi()) {
            if (provokedBy != null && (!provokedBy.isAlive() || provokedBy.isRemoved()
                    || distanceToSqr(provokedBy) > 24.0 * 24.0
                    || provokedBy instanceof Player player && (player.isCreative() || player.isSpectator()))) {
                provokedBy = null;
            }
            if (provokedBy != null && getTarget() == null && getSensing().hasLineOfSight(provokedBy)) {
                setTarget(provokedBy);              // lost sight for a moment: back after them
            }
            LivingEntity target = getTarget();
            if (!level().isDarkOutside() && target != null && target != provokedBy) {
                setTarget(null);                    // by day it only fights whoever woke it
            }
            setAwake(level().isDarkOutside() || getTarget() != null || provokedBy != null);
        }
    }

    /** How far it sits (0 standing, 1 sitting), between ticks. */
    public float sitAmount(float partialTicks) {
        return sitBefore + (sit - sitBefore) * partialTicks;
    }

    /** Roots burst from the ground under the target and hold it. */
    public void rootGrip(ServerLevel level, LivingEntity target) {
        BlockParticleOption roots = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState());
        level.sendParticles(roots, target.getX(), target.getY() + 0.1, target.getZ(), 30, 0.4, 0.1, 0.4, 0.15);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.HANGING_ROOTS.defaultBlockState()),
                target.getX(), target.getY() + 0.4, target.getZ(), 12, 0.3, 0.3, 0.3, 0.05);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.ROOTED_DIRT_BREAK,
                getSoundSource(), 1.0F, 0.7F);
        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, RootGripGoal.HOLD_TICKS, 2), this);
    }

    /** Wood: fire hurts it twice as much. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, source.is(DamageTypeTags.IS_FIRE) ? amount * 2.0F : amount);
        if (hurt && source.getEntity() instanceof LivingEntity attacker && attacker != this) {
            provokedBy = attacker;                  // woken up: it stands up at once and stays awake while it fights
            setAwake(true);
        }
        return hurt;
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        level.broadcastEntityEvent(this, EVENT_SWING);
        playSound(SoundEvents.CREAKING_ATTACK, 1.0F, 0.9F);
        return super.doHurtTarget(level, target);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_SWING) {
            swingAnimationState.start(tickCount);
        } else if (id == EVENT_ROOTS) {
            rootsAnimationState.start(tickCount);
        } else {
            super.handleEntityEvent(id);
        }
    }

    // ------------------------------------------------------------------ sounds (creaking wood)

    @Override
    protected SoundEvent getAmbientSound() {
        return isAwake() ? SoundEvents.CREAKING_AMBIENT : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.WOOD_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WOOD_BREAK;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.WOOD_STEP, 0.4F, 0.8F);
    }
}
