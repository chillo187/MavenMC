package net.mavenmc.monsters.frilllizard;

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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The Frill Lizard (working name; owner concept sheet 2026-12-13): a big, long lizard with a fan of blue-green
 * spikes around its head that can be tamed and ridden. Owner 2026-12-13:
 * <ul>
 * <li>neutral and very fast; it runs away from players who do not sneak up on it, not from players in creative mode
 * ({@link FleePlayerGoal});</li>
 * <li>attacked, it spits at the attacker - poison and blindness for 20 s ({@link LizardSpit}) - flees very fast and
 * buries itself in the ground or in a wall, and is gone (despawns);</li>
 * <li>tamed with golden carrots: each one has a 10 % chance; tamed, it no longer runs away or buries itself;</li>
 * <li>tamed, it can be ridden; it needs a saddle - without one it throws its rider off after 3 s, with one the rider
 * steers it like a horse. Shears take the saddle off again (as on vanilla mounts); it drops its saddle when it
 * dies.</li>
 * </ul>
 * Values (own choice): 24 health, speed 0.3 (a fast horse), climbs full blocks like a horse. A tamed lizard still
 * spits at others who attack it, never at its owner.
 */
public class FrillLizard extends TamableAnimal {
    public static final byte EVENT_SPIT = 10;
    public static final float TAME_CHANCE = 0.1F;
    /** Without a saddle it throws its rider off after 3 s. */
    public static final int THROW_OFF_TICKS = 60;
    /** After the spit it runs for 2.5 s (or until it runs into a wall), then buries itself for 2 s and is gone. */
    public static final int FLEE_TICKS = 50;
    public static final int BURROW_TICKS = 40;
    public static final byte BURROW_NONE = 0;
    public static final byte BURROW_GROUND = 1;
    public static final byte BURROW_WALL = 2;
    static final double FLEE_SPEED = 2.0;
    /** It is drawn this much larger than its model (owner 2026-12-13: about 20 % bigger). */
    public static final float RENDER_SCALE = 1.15F;
    /** Running, it presses its body this many model pixels lower; saddle and rider go down with it. */
    public static final float RUN_DROP_PIXELS = 3.0F;

    private static final EntityDataAccessor<Boolean> DATA_SADDLE = SynchedEntityData.defineId(FrillLizard.class,
            EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> DATA_BURROW = SynchedEntityData.defineId(FrillLizard.class,
            EntityDataSerializers.BYTE);

    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState spitAnimationState = new AnimationState();
    /** Whoever attacked it: it runs from them (untamed), then buries itself. */
    LivingEntity fleeFrom;
    int fleeTicks;
    private int burrowTicks;
    private int unsaddledRideTicks;

    public FrillLizard(EntityType<? extends FrillLizard> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return TamableAnimal.createAnimalAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FleeAndBurrowGoal(this));
        goalSelector.addGoal(2, new FleePlayerGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.4) {
            @Override
            public boolean canUse() {
                return !isVehicle() && super.canUse();
            }
        });
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SADDLE, false);
        builder.define(DATA_BURROW, BURROW_NONE);
    }

    public boolean hasSaddle() {
        return entityData.get(DATA_SADDLE);
    }

    public void setSaddle(boolean saddle) {
        entityData.set(DATA_SADDLE, saddle);
    }

    /** {@link #BURROW_NONE}, or how it is burying itself: into the ground or into a wall. */
    public byte burrowMode() {
        return entityData.get(DATA_BURROW);
    }

    public boolean isBurrowing() {
        return burrowMode() != BURROW_NONE;
    }

    /**
     * Whether it runs from this player: untamed, from anyone in survival or adventure who does not sneak (owner
     * 2026-12-13: not from players in creative mode).
     */
    public boolean fearsPlayer(Player player) {
        return !isTame() && !player.isShiftKeyDown() && !player.isSpectator() && !player.isCreative()
                && player.isAlive();
    }

    // ------------------------------------------------------------------ taming, saddle, riding

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isBurrowing()) {
            return InteractionResult.PASS;
        }
        if (!isTame()) {
            if (!stack.is(Items.GOLDEN_CARROT)) {
                return super.mobInteract(player, hand);
            }
            if (!level().isClientSide()) {
                if (!player.isCreative()) {
                    stack.shrink(1);
                }
                playSound(SoundEvents.ARMADILLO_EAT, 1.0F, 1.0F);
                if (random.nextFloat() < TAME_CHANCE) {
                    tame(player);
                    getNavigation().stop();
                    fleeTicks = 0;
                    fleeFrom = null;
                    level().broadcastEntityEvent(this, (byte) 7);      // hearts (vanilla taming)
                } else {
                    level().broadcastEntityEvent(this, (byte) 6);      // smoke (vanilla taming)
                }
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.is(Items.SADDLE) && !hasSaddle()) {
            if (!level().isClientSide()) {
                setSaddle(true);
                if (!player.isCreative()) {
                    stack.shrink(1);
                }
                playSound(SoundEvents.HORSE_SADDLE.value(), 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.is(Items.SHEARS) && hasSaddle() && !isVehicle()) {
            if (level() instanceof ServerLevel server) {
                setSaddle(false);
                spawnAtLocation(server, Items.SADDLE);
                playSound(SoundEvents.SADDLE_UNEQUIP.value(), 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        if (!player.isShiftKeyDown() && !isVehicle()) {
            if (!level().isClientSide()) {
                getNavigation().stop();
                player.startRiding(this);
            }
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    /** Only a saddled lizard can be steered (like a horse); unsaddled it goes its own way and throws its rider off. */
    @Override
    public LivingEntity getControllingPassenger() {
        return hasSaddle() && getFirstPassenger() instanceof Player player ? player : null;
    }

    @Override
    protected void tickRidden(Player player, Vec3 travelVector) {
        super.tickRidden(player, travelVector);
        setRot(player.getYRot(), player.getXRot() * 0.5F);
        yRotO = getYRot();
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    /** The rider's input as on a horse: sideways at half speed, backwards at a quarter. */
    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 travelVector) {
        float forward = player.zza <= 0.0F ? player.zza * 0.25F : player.zza;
        return new Vec3(player.xxa * 0.5F, 0.0, forward);
    }

    /** The rider sits on the saddle and goes down with the body when it runs low (owner 2026-12-13). */
    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        float drop = RUN_DROP_PIXELS / 16.0F * RENDER_SCALE * runAmount(walkAnimation.speed());
        return super.getPassengerAttachmentPoint(passenger, dimensions, scale).subtract(0.0, drop * scale, 0.0);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        return (float) getAttributeValue(Attributes.MOVEMENT_SPEED);
    }

    // ------------------------------------------------------------------ spit, flight, burrowing

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (isBurrowing()) {
            return false;                                   // already half in the ground
        }
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && isAlive() && source.getEntity() instanceof LivingEntity attacker && attacker != this) {
            if (!isTame() || !isOwnedBy(attacker)) {
                spit(attacker);
            }
            if (!isTame()) {
                ejectPassengers();
                fleeFrom = attacker;
                fleeTicks = FLEE_TICKS;
            }
        }
        return hurt;
    }

    /** Spits at the target: poison and blindness for 20 s. */
    public void spit(LivingEntity target) {
        level().broadcastEntityEvent(this, EVENT_SPIT);
        getLookControl().setLookAt(target, 60.0F, 60.0F);
        LizardSpit spit = new LizardSpit(level(), this);
        Vec3 mouth = position().add(Vec3.directionFromRotation(0.0F, yBodyRot).scale(1.5)).add(0.0, 1.4, 0.0);
        spit.setPos(mouth);
        double dx = target.getX() - mouth.x;
        double dy = target.getEyeY() - 0.2 - mouth.y;
        double dz = target.getZ() - mouth.z;
        spit.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.1, dz, 1.5F, 2.0F);
        level().addFreshEntity(spit);
        playSound(SoundEvents.LLAMA_SPIT, 1.0F, 0.8F);
    }

    /** It buries itself: into the ground, or into the wall in front of it; it is gone after 2 s. */
    public void startBurrow(byte mode) {
        entityData.set(DATA_BURROW, mode);
        burrowTicks = 0;
        getNavigation().stop();
        ejectPassengers();
        setNoGravity(true);
        noPhysics = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            idleAnimationState.startIfStopped(tickCount);
            if (spitAnimationState.isStarted() && spitAnimationState.getTimeInMillis(tickCount) > 700L) {
                spitAnimationState.stop();
            }
            return;
        }
        if (isBurrowing()) {
            tickBurrow((ServerLevel) level());
            return;
        }
        if (isVehicle() && !hasSaddle()) {
            if (++unsaddledRideTicks >= THROW_OFF_TICKS) {
                ejectPassengers();                          // owner 2026-12-13: no saddle - thrown off after 3 s
                playSound(SoundEvents.ARMADILLO_HURT, 1.0F, 1.2F);
                unsaddledRideTicks = 0;
            }
        } else {
            unsaddledRideTicks = 0;
        }
    }

    private void tickBurrow(ServerLevel level) {
        burrowTicks++;
        boolean wall = burrowMode() == BURROW_WALL;
        Vec3 step = wall ? Vec3.directionFromRotation(0.0F, yBodyRot).scale(0.1) : new Vec3(0.0, -0.055, 0.0);
        setDeltaMovement(Vec3.ZERO);
        setPos(position().add(step));
        BlockPos at = wall ? BlockPos.containing(position().add(Vec3.directionFromRotation(0.0F, yBodyRot).scale(0.9)))
                : blockPosition().below();
        BlockState state = level.getBlockState(at);
        if (state.isAir()) {
            state = Blocks.DIRT.defaultBlockState();
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), getX(), getY() + 0.2, getZ(), 8,
                0.5, 0.2, 0.5, 0.1);
        if (burrowTicks % 6 == 1) {
            playSound(SoundEvents.GRAVEL_BREAK, 1.0F, 0.9F + random.nextFloat() * 0.2F);
        }
        if (burrowTicks >= BURROW_TICKS) {
            discard();                                      // owner 2026-12-13: buried itself, gone
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_SPIT) {
            spitAnimationState.start(tickCount);
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** How fast it moves on the client, 0 (standing, strolling) to 1 (running): sets the neck's lean and the fan. */
    public static float runAmount(float walkAnimationSpeed) {
        return Mth.clamp((walkAnimationSpeed - 0.45F) / 0.35F, 0.0F, 1.0F);
    }

    // ------------------------------------------------------------------ the rest

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
        super.dropCustomDeathLoot(level, source, killedByPlayer);
        if (hasSaddle()) {
            spawnAtLocation(level, Items.SADDLE);
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("Saddle", hasSaddle() ? 1 : 0);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setSaddle(input.getIntOr("Saddle", 0) == 1);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;                                       // tamed with golden carrots, not bred
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return null;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ARMADILLO_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.ARMADILLO_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ARMADILLO_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.ARMADILLO_STEP, 0.3F, 1.1F);
    }
}
