package net.mavenmc.monsters.carnivorousplant;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * The Carnivorous Plant (working name; owner concept sheet "Fleischfressende Pflanze" 2026-12-13). Owner: stationary
 * and poisonous, hostile; it rears back to snap and has a little reach with its long flexible stem - realistic, like a
 * carnivorous plant. Behaviour:
 * <ul>
 * <li>it never moves from its spot (no walking, cannot be pushed or knocked back); it only turns towards its prey;</li>
 * <li>it notices players 12 blocks away and attacks those who come within 3.5 blocks (centre to centre; owner
 * 2026-12-13: one block more reach, two blocks more aggro range): it rears back and opens its jaw, then whips
 * forward on its stretching stem and bites ({@link SnapGoal}); the bite poisons like the vanilla cave spider's -
 * 7 s on normal, 15 s on hard, none on easy;</li>
 * <li>poison drool drips from its mouth; poison does not harm it.</li>
 * </ul>
 * Values (owner: attributes are mine to choose): 24 health, armour 2, bite 4 plus poison.
 */
public class CarnivorousPlant extends Monster {
    public static final byte EVENT_SNAP = 4;
    /** Reach of the bite, from its centre to the prey's, horizontally (the stretched stem reaches about 3 blocks). */
    public static final double REACH = 3.5;
    /** Its head is about 1.5 blocks up; it bites prey whose feet are at most this far above or below its own. */
    public static final double REACH_UP = 2.0;
    private static final int POISON_GREEN = 0xD6EE44;

    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState snapAnimationState = new AnimationState();

    public CarnivorousPlant(EntityType<? extends CarnivorousPlant> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.ARMOR, 2.0)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.FOLLOW_RANGE, 12.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new SnapGoal(this));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** Whether the prey is within reach of the bite. */
    public boolean canReach(LivingEntity prey, double extra) {
        double dx = prey.getX() - getX();
        double dz = prey.getZ() - getZ();
        double reach = REACH + extra;
        return dx * dx + dz * dz <= reach * reach && Math.abs(prey.getY() - getY()) <= REACH_UP
                && getSensing().hasLineOfSight(prey);
    }

    /** The snap (wind-up and strike) starts: the clients play it. */
    public void startSnap() {
        level().broadcastEntityEvent(this, EVENT_SNAP);
    }

    /** The bite at the end of the snap: damage plus the cave spider's poison. */
    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        playSound(SoundEvents.EVOKER_FANGS_ATTACK, 1.0F, 1.2F);
        if (!super.doHurtTarget(level, target)) {
            return false;
        }
        int seconds = level.getDifficulty() == Difficulty.HARD ? 15 : level.getDifficulty() == Difficulty.NORMAL ? 7 : 0;
        if (seconds > 0 && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.POISON, seconds * 20, 0), this);
        }
        return true;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_SNAP) {
            snapAnimationState.start(tickCount);
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public void aiStep() {
        setDeltaMovement(0.0, getDeltaMovement().y, 0.0);        // rooted: no push, knock or current moves it
        super.aiStep();
        setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
        setYBodyRot(getYHeadRot());                                // the whole plant turns to face its prey
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            idleAnimationState.startIfStopped(tickCount);
            if (snapAnimationState.isStarted() && snapAnimationState.getTimeInMillis(tickCount) > 1400L) {
                snapAnimationState.stop();
            }
            if (random.nextInt(25) == 0) {
                drool();
            }
        }
    }

    /** A drop of poison drool falls from its mouth (the sheet shows it dripping). */
    private void drool() {
        float yaw = yBodyRot * Mth.DEG_TO_RAD;
        double forward = 0.45;
        double x = getX() - Mth.sin(yaw) * forward + (random.nextDouble() - 0.5) * 0.6;
        double z = getZ() + Mth.cos(yaw) * forward + (random.nextDouble() - 0.5) * 0.6;
        level().addParticle(new DustParticleOptions(POISON_GREEN, 0.8F), x, getY() + 1.0, z, 0.0, -0.05, 0.0);
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.is(MobEffects.POISON) && super.canBeAffected(effect);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity entity) {
        // rooted: other entities cannot push it
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BIG_DRIPLEAF_TILT_UP;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.AZALEA_LEAVES_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AZALEA_BREAK;
    }
}
