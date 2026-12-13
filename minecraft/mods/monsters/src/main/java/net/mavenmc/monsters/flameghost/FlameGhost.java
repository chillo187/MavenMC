package net.mavenmc.monsters.flameghost;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Flame Ghost (owner concept sheet "Flammengeist" 2026-12-13): a horned ghost of glowing rock whose body ends in
 * a flame. Owner: it hovers, it does not fly - so it moves over the ground like a walking mob (its model floats a
 * hand's breadth above it), sinks slowly when it drifts over an edge and takes no fall damage. Only the sheet's
 * normal attack (owner): it keeps its distance and shoots a fireball - the vanilla small fireball, like the blaze's
 * (5 damage, sets its target on fire; fire on blocks follows the mob griefing game rule like every vanilla fireball).
 * Values: 24 health, armour 2, one fireball every 2.5 s up to 14 blocks.
 */
public class FlameGhost extends Monster implements RangedAttackMob {
    public static final int SHOT_INTERVAL_TICKS = 50;
    public static final float SHOT_RANGE = 14.0F;
    /** Hand the fireball leaves: this far in front of and to the right of the ghost, at this height. */
    public static final double HAND_FORWARD = 0.75;
    public static final double HAND_RIGHT = 0.45;
    public static final double HAND_HEIGHT = 1.35;
    /** Entity event: a fireball was shot (arm animation and sparks on the client). */
    public static final byte EVENT_SHOOT = 4;

    public final AnimationState hoverAnimationState = new AnimationState();
    public final AnimationState shootAnimationState = new AnimationState();

    public FlameGhost(EntityType<? extends FlameGhost> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.ARMOR, 2.0)
                .add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.FOLLOW_RANGE, 28.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0, SHOT_INTERVAL_TICKS, SHOT_RANGE));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** Hovering: over an edge the ghost sinks slowly instead of falling (like the chicken; no flying). */
    @Override
    public void aiStep() {
        super.aiStep();
        Vec3 movement = getDeltaMovement();
        if (!onGround() && movement.y < 0.0) {
            setDeltaMovement(movement.multiply(1.0, 0.6, 1.0));
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            hoverAnimationState.startIfStopped(tickCount);
            clientParticles();
        }
    }

    /** The right hand, stretched forward (body direction). */
    public Vec3 handPosition() {
        float yaw = yBodyRot * Mth.DEG_TO_RAD;
        double forwardX = -Mth.sin(yaw);
        double forwardZ = Mth.cos(yaw);
        return position().add(forwardX * HAND_FORWARD - forwardZ * HAND_RIGHT, HAND_HEIGHT,
                forwardZ * HAND_FORWARD + forwardX * HAND_RIGHT);
    }

    /** Concept "Feuerkugel schiessen": one vanilla small fireball from the right hand at the target's middle. */
    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        Vec3 hand = handPosition();
        Vec3 direction = new Vec3(target.getX() - hand.x, target.getY(0.5) - hand.y, target.getZ() - hand.z);
        SmallFireball fireball = new SmallFireball(level(), this, direction.normalize());
        fireball.setPos(hand.x, hand.y, hand.z);
        level().addFreshEntity(fireball);
        playSound(SoundEvents.BLAZE_SHOOT, 1.0F, 0.9F + getRandom().nextFloat() * 0.2F);
        level().broadcastEntityEvent(this, EVENT_SHOOT);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_SHOOT) {
            shootAnimationState.start(tickCount);
            RandomSource random = getRandom();
            Vec3 hand = handPosition();
            for (int i = 0; i < 8; i++) {
                level().addParticle(i < 6 ? ParticleTypes.FLAME : ParticleTypes.LAVA, hand.x, hand.y, hand.z,
                        random.nextGaussian() * 0.05, random.nextGaussian() * 0.05, random.nextGaussian() * 0.05);
            }
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** Concept: "schwebt, leichtes Flackern" - small flames rise from the flame it floats on, a little smoke. */
    private void clientParticles() {
        RandomSource random = getRandom();
        if (random.nextInt(3) == 0) {
            level().addParticle(random.nextInt(4) == 0 ? ParticleTypes.FLAME : ParticleTypes.SMALL_FLAME,
                    getX() + random.nextGaussian() * 0.15, getY() + 0.25 + random.nextDouble() * 0.6,
                    getZ() + random.nextGaussian() * 0.15, 0.0, 0.01, 0.0);
        }
        if (random.nextInt(12) == 0) {
            level().addParticle(ParticleTypes.SMOKE, getX() + random.nextGaussian() * 0.2, getY() + 1.2,
                    getZ() + random.nextGaussian() * 0.2, 0.0, 0.03, 0.0);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BLAZE_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.BLAZE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BLAZE_DEATH;
    }

    /** It hovers: no footsteps. */
    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    /** Blaze voice, a little higher and quieter: a lighter thing than a blaze. */
    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 1.25F;
    }

    @Override
    protected float getSoundVolume() {
        return 0.7F;
    }
}
