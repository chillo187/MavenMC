package net.mavenmc.monsters.rootbiter;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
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
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The Root Biter (working name; owner concept sheet "Wurzelbeisser" 2026-12-13): a living grass block. After the
 * sheet:
 * <ul>
 * <li>it buries itself in the ground and camouflages as a plant - with no target it digs in on dirt or grass, and
 * only its tuft of grass sticks out of the ground; it waits until someone comes close;</li>
 * <li>attack: it bites at the player's feet;</li>
 * <li>special: in a fight it dives under the earth and comes up again somewhere else, close to its target;</li>
 * <li>effects: dirt particles when it digs in and comes out.</li>
 * </ul>
 * Values: 12 health, bite 3, nimble. Buried it is not pushed around; it comes up when it is hit or a player steps
 * within 2.5 blocks. A new Root Biter on diggable ground starts buried, one without a target digs in after 5 to 8 s,
 * and one whose target stays more than 10 blocks away for 3 s gives up and digs in again (owner 2026-12-13: they
 * should wait in the ground, not all run at the player at once).
 */
public class RootBiter extends Monster {
    public static final byte EVENT_BITE = 4;
    public static final int DIG_TICKS = 20;
    public static final int RISE_TICKS = 15;
    public static final int TUNNEL_TICKS = 30;
    public static final double AMBUSH_RANGE = 2.5;

    /** What the Root Biter is doing; the client draws the body sinking into or rising out of the ground. */
    public enum Phase {
        UP, DIGGING, BURIED, TUNNEL, RISING;

        static Phase of(int ordinal) {
            Phase[] all = values();
            return ordinal >= 0 && ordinal < all.length ? all[ordinal] : UP;
        }
    }

    private static final EntityDataAccessor<Integer> DATA_PHASE = SynchedEntityData.defineId(RootBiter.class,
            EntityDataSerializers.INT);

    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState biteAnimationState = new AnimationState();
    public final AnimationState hiddenAnimationState = new AnimationState();
    private int phaseTicks;
    private boolean tunnelAfterDig;
    private int idleTicks;
    private int idleDigAfter;
    private int farTicks;
    private int nextTunnelAt;
    /** Created just now (not loaded from a save): it settles into the ground right away. */
    private boolean fresh = true;

    public RootBiter(EntityType<? extends RootBiter> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 12.0)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, false) {
            @Override
            public boolean canUse() {
                return isUp() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return isUp() && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8) {
            @Override
            public boolean canUse() {
                return isUp() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return isUp() && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F) {
            @Override
            public boolean canUse() {
                return isUp() && super.canUse();
            }
        });
        goalSelector.addGoal(7, new RandomLookAroundGoal(this) {
            @Override
            public boolean canUse() {
                return isUp() && super.canUse();
            }
        });
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PHASE, Phase.UP.ordinal());
    }

    public Phase phase() {
        return Phase.of(entityData.get(DATA_PHASE));
    }

    /** Ticks since the current phase began (counted on both sides). */
    public int phaseTicks() {
        return phaseTicks;
    }

    public boolean isUp() {
        return phase() == Phase.UP;
    }

    /** Hidden: buried, digging in, tunnelling or coming up - it cannot walk or bite. */
    public boolean isHidden() {
        return phase() != Phase.UP;
    }

    void setPhase(Phase phase) {
        fresh = false;
        entityData.set(DATA_PHASE, phase.ordinal());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (DATA_PHASE.equals(accessor)) {
            phaseTicks = 0;
            refreshDimensions();
        }
    }

    /** Buried only the tuft sticks out: half a block high. */
    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        EntityDimensions full = super.getDefaultDimensions(pose);
        Phase phase = phase();
        return phase == Phase.BURIED || phase == Phase.TUNNEL ? full.scale(1.0F, 0.6F) : full;
    }

    @Override
    public boolean isPushable() {
        return isUp() && super.isPushable();
    }

    /** Diggable ground under it: grass, dirt, podzol, mycelium, moss, mud and the like. */
    public boolean onDiggableGround() {
        if (!onGround()) {
            return false;
        }
        BlockState below = getBlockStateOn();
        return below.is(BlockTags.DIRT) || below.is(Blocks.GRASS_BLOCK) || below.is(Blocks.DIRT)
                || below.is(Blocks.COARSE_DIRT) || below.is(Blocks.ROOTED_DIRT) || below.is(Blocks.PODZOL)
                || below.is(Blocks.MYCELIUM) || below.is(Blocks.MOSS_BLOCK) || below.is(Blocks.MUD);
    }

    @Override
    public void tick() {
        super.tick();
        phaseTicks++;
        Phase phase = phase();
        if (level().isClientSide()) {
            if (phase == Phase.BURIED) {
                hiddenAnimationState.startIfStopped(tickCount);
            } else {
                hiddenAnimationState.stop();
                idleAnimationState.startIfStopped(tickCount);
            }
            if (phase == Phase.DIGGING || phase == Phase.RISING || phase == Phase.TUNNEL && phaseTicks < 10) {
                dirtParticles(3);
            }
            return;
        }
        if (phase != Phase.UP) {
            getNavigation().stop();
            setDeltaMovement(getDeltaMovement().multiply(0.0, 1.0, 0.0));
        }
        switch (phase) {
            case UP -> tickUp();
            case DIGGING -> {
                if (phaseTicks >= DIG_TICKS) {
                    setPhase(tunnelAfterDig ? Phase.TUNNEL : Phase.BURIED);
                }
            }
            case BURIED -> tickBuried();
            case TUNNEL -> {
                if (phaseTicks >= TUNNEL_TICKS) {
                    resurface();
                }
            }
            case RISING -> {
                if (phaseTicks >= RISE_TICKS) {
                    setPhase(Phase.UP);
                    nextTunnelAt = tickCount + 160 + getRandom().nextInt(100);
                }
            }
        }
    }

    private void tickUp() {
        if (isNoAi()) {
            return;
        }
        if (fresh && tickCount > 2) {
            fresh = false;
            if (onDiggableGround()) {
                setPhase(Phase.BURIED);         // starts camouflaged, like it has always been there
                return;
            }
        }
        LivingEntity target = getTarget();
        if (target == null) {
            if (idleDigAfter == 0) {
                idleDigAfter = 100 + getRandom().nextInt(60);
            }
            idleTicks++;
            if (idleTicks >= idleDigAfter && onDiggableGround()) {
                dig(false);
            }
            return;
        }
        idleTicks = 0;
        farTicks = distanceToSqr(target) > 10.0 * 10.0 ? farTicks + 1 : 0;
        if (farTicks > 60 && onDiggableGround()) {
            setTarget(null);                    // too far away: back into hiding
            dig(false);
            return;
        }
        if (nextTunnelAt == 0) {
            nextTunnelAt = tickCount + 160 + getRandom().nextInt(100);
        }
        if (tickCount >= nextTunnelAt && onDiggableGround() && target.isAlive()) {
            dig(true);
        }
    }

    private void tickBuried() {
        if (isNoAi() || (tickCount + getId()) % 5 != 0) {
            return;
        }
        LivingEntity target = getTarget();
        Player near = level().getNearestPlayer(this, AMBUSH_RANGE);
        if (near != null && !near.isCreative() && !near.isSpectator()) {
            setTarget(near);
            rise();
        } else if (target != null && target.isAlive() && distanceToSqr(target) <= AMBUSH_RANGE * AMBUSH_RANGE) {
            rise();
        }
    }

    /** Digs in: to hide (camouflage) or to tunnel to another place. */
    public void dig(boolean tunnel) {
        tunnelAfterDig = tunnel;
        idleTicks = 0;
        idleDigAfter = 0;
        farTicks = 0;
        setPhase(Phase.DIGGING);
        playSound(SoundEvents.ROOTED_DIRT_BREAK, 1.0F, 0.8F);
    }

    /** Comes up where it is. */
    public void rise() {
        setPhase(Phase.RISING);
        playSound(SoundEvents.ROOTED_DIRT_BREAK, 1.0F, 1.1F);
    }

    /** End of a tunnel: comes up close to its target (2 to 4 blocks away) where there is ground, else where it is. */
    private void resurface() {
        LivingEntity target = getTarget();
        if (target != null && target.isAlive()) {
            BlockPos spot = findSpotNear(target);
            if (spot != null) {
                teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
            }
        }
        rise();
    }

    private BlockPos findSpotNear(LivingEntity target) {
        RandomSource random = getRandom();
        for (int attempt = 0; attempt < 12; attempt++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            double distance = 2.0 + random.nextDouble() * 2.0;
            int x = Mth.floor(target.getX() + Mth.cos(angle) * distance);
            int z = Mth.floor(target.getZ() + Mth.sin(angle) * distance);
            for (int dy = 2; dy >= -3; dy--) {
                BlockPos pos = new BlockPos(x, Mth.floor(target.getY()) + dy, z);
                BlockState below = level().getBlockState(pos.below());
                if (below.isFaceSturdy(level(), pos.below(), Direction.UP)
                        && level().getBlockState(pos).getCollisionShape(level(), pos).isEmpty()
                        && level().getBlockState(pos.above()).getCollisionShape(level(), pos.above()).isEmpty()
                        && level().getFluidState(pos).isEmpty()) {
                    return pos;
                }
            }
        }
        return null;
    }

    private void dirtParticles(int count) {
        RandomSource random = getRandom();
        BlockState ground = level().getBlockState(blockPosition().below());
        if (ground.isAir()) {
            return;
        }
        BlockParticleOption dirt = new BlockParticleOption(ParticleTypes.BLOCK, ground);
        for (int i = 0; i < count; i++) {
            level().addParticle(dirt, getX() + random.nextGaussian() * 0.35, getY() + 0.05,
                    getZ() + random.nextGaussian() * 0.35, random.nextGaussian() * 0.08, 0.2, random.nextGaussian() * 0.08);
        }
    }

    /** Tunnelling under the earth nothing reaches it; buried or digging in, a hit makes it come up. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        Phase phase = phase();
        if (phase == Phase.TUNNEL && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && isAlive()) {
            if (phase == Phase.BURIED || phase == Phase.DIGGING) {
                rise();
            } else if (phase == Phase.UP && getHealth() < getMaxHealth() * 0.6F && onDiggableGround()
                    && getRandom().nextInt(4) == 0) {
                dig(true);
            }
        }
        return hurt;
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        level.broadcastEntityEvent(this, EVENT_BITE);
        playSound(SoundEvents.FOX_BITE, 1.0F, 0.7F);
        return super.doHurtTarget(level, target);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_BITE) {
            biteAnimationState.start(tickCount);
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("Buried", phase() == Phase.BURIED ? 1 : 0);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        fresh = false;
        setPhase(input.getIntOr("Buried", 0) == 1 ? Phase.BURIED : Phase.UP);
    }

    // ------------------------------------------------------------------ sounds

    /** Buried it keeps quiet - it is a plant now. */
    @Override
    protected SoundEvent getAmbientSound() {
        return isHidden() ? null : SoundEvents.ROOTED_DIRT_STEP;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.ROOTED_DIRT_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ROOTED_DIRT_BREAK;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.GRASS_STEP, 0.3F, 1.2F);
    }
}
