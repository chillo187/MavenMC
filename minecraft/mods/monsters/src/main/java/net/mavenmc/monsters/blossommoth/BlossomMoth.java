package net.mavenmc.monsters.blossommoth;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Blossom Moth (working name; owner concept sheet "Bluetenmotte" 2026-12-13): a fuzzy moth with wings like pink
 * flowers. After the sheet:
 * <ul>
 * <li>peaceful - it flies from flower to flower and over meadows ({@link FlowerVisitGoal}, {@link MothWanderGoal});
 * it turns aggressive when threatened: whoever hurts one makes it and the moths around it attack (like bees);</li>
 * <li>attack: a dive at its target ({@link DiveGoal});</li>
 * <li>special: a pollen cloud that blinds briefly - shaken out where a dive hits;</li>
 * <li>effects: yellow pollen in the air.</li>
 * </ul>
 * Values: 8 health, dive 3, blindness 2.5 s. Anger lasts 20 s.
 * <p>Flight (owner 2026-12-13): slow and calm like a butterfly - a low flying speed, short flights close over the
 * ground with rests in between, soft wing beats up and down; at a flower it hangs still above it. Now and then it
 * settles on a tree trunk (or another wall when there is no tree), climbs a little and rests there with slow wing
 * movements ({@link RestOnWallGoal}). It does not hunt for long: after 1 to 3 dives it leaves its attacker alone.
 */
public class BlossomMoth extends PathfinderMob {
    public static final int ANGER_TICKS = 400;
    public static final byte EVENT_DIVE = 4;
    public static final byte EVENT_POLLEN = 5;
    public static final int POLLEN_COLOUR = 0xFED45A;
    public static final double POLLEN_RADIUS = 3.0;
    public static final int BLINDNESS_TICKS = 50;

    public final AnimationState flutterAnimationState = new AnimationState();
    public final AnimationState diveAnimationState = new AnimationState();
    public final AnimationState pollenAnimationState = new AnimationState();
    public final AnimationState restAnimationState = new AnimationState();
    private static final EntityDataAccessor<Boolean> DATA_CLINGING = SynchedEntityData.defineId(BlossomMoth.class,
            EntityDataSerializers.BOOLEAN);
    private int angerUntil;
    private int divesLeft;

    public BlossomMoth(EntityType<? extends BlossomMoth> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl<>(this, 20, true);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.0)
                .add(Attributes.FLYING_SPEED, 0.12)
                .add(Attributes.MOVEMENT_SPEED, 0.1)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    /** Flying like the bee and the allay. */
    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        navigation.setRequiredPathLength(48.0F);
        return navigation;
    }

    @Override
    public void travel(Vec3 input) {
        travelFlying(input, getSpeed());
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, new DiveGoal(this));
        goalSelector.addGoal(4, new FlowerVisitGoal(this));
        goalSelector.addGoal(5, new RestOnWallGoal(this));      // flowers come first, then a rest on a trunk
        goalSelector.addGoal(6, new MothWanderGoal(this));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        // Neutral: only whoever hurts it becomes its target, and it calls the moths around it (like bees).
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
    }

    @Override
    public void setTarget(LivingEntity target) {
        if (target != null && target != getTarget()) {
            angerUntil = tickCount + ANGER_TICKS;
            divesLeft = 1 + getRandom().nextInt(3);
        }
        super.setTarget(target);
    }

    /** One dive done; after the last one it leaves its attacker alone (owner 2026-12-13: 1 to 3 dives). */
    public void diveDone() {
        if (--divesLeft <= 0) {
            setTarget(null);
        }
    }

    public int divesLeft() {
        return divesLeft;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CLINGING, false);
    }

    /** Whether it sits on a tree trunk or a wall (drawn upright against it, resting). */
    public boolean isClinging() {
        return entityData.get(DATA_CLINGING);
    }

    public void setClinging(boolean clinging) {
        entityData.set(DATA_CLINGING, clinging);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (isClinging()) {
                flutterAnimationState.stop();
                restAnimationState.startIfStopped(tickCount);
            } else {
                restAnimationState.stop();
                flutterAnimationState.startIfStopped(tickCount);
            }
            if (!isClinging() && getRandom().nextInt(10) == 0) {
                level().addParticle(pollen(0.5F), getRandomX(0.9), getY() + getRandom().nextDouble() * 0.6,
                        getRandomZ(0.9), 0.0, -0.02, 0.0);
            }
            return;
        }
        if (getTarget() != null && tickCount > angerUntil) {
            setTarget(null);
        }
    }

    static DustParticleOptions pollen(float scale) {
        return new DustParticleOptions(POLLEN_COLOUR, scale);
    }

    /** The pollen cloud: yellow dust all around, everything living in it (except moths) is blinded briefly. */
    public void releasePollen(ServerLevel level) {
        playSound(SoundEvents.BEE_POLLINATE, 1.0F, 0.7F);
        level.sendParticles(pollen(1.0F), getX(), getY() + 0.3, getZ(), 70, POLLEN_RADIUS * 0.4, 0.6,
                POLLEN_RADIUS * 0.4, 0.02);
        List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(POLLEN_RADIUS),
                e -> e != this && e.isAlive() && !(e instanceof BlossomMoth)
                        && distanceToSqr(e) <= POLLEN_RADIUS * POLLEN_RADIUS);
        for (LivingEntity e : near) {
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLINDNESS_TICKS, 0), this);
        }
    }

    /** Sitting on a wall it never takes suffocation damage from it (owner 2026-12-13: moths died on some walls). */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (isClinging() && source.is(DamageTypes.IN_WALL)) {
            return false;
        }
        return super.hurtServer(level, source, amount);
    }

    /** A dive hits: the touch hurts and the moth shakes out its pollen cloud. */
    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        playSound(SoundEvents.PHANTOM_BITE, 0.6F, 1.6F);
        boolean hurt = super.doHurtTarget(level, target);
        level.broadcastEntityEvent(this, EVENT_POLLEN);
        releasePollen(level);
        return hurt;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_DIVE) {
            diveAnimationState.start(tickCount);
        } else if (id == EVENT_POLLEN) {
            pollenAnimationState.start(tickCount);
        } else {
            super.handleEntityEvent(id);
        }
    }

    // ------------------------------------------------------------------ sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return null;            // a quiet creature: only its wings
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.BAT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BAT_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.8F;
    }
}
