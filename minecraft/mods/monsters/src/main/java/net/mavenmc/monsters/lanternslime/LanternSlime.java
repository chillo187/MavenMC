package net.mavenmc.monsters.lanternslime;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Lantern Slime (working name; owner 2026-12-13): a small, half see-through, glowing plant slime that floats
 * slowly through the air like a lantern. Owner:
 * <ul>
 * <li>neutral - it leaves everyone alone; whoever hurts one makes it and the Lantern Slimes around it bump into him
 * for a while (like bees), for 20 s;</li>
 * <li>it gives off light - real light (level 12) through an invisible {@link LanternLightBlock} where it floats;</li>
 * <li>swarms - Lantern Slimes close to each other form swarms of up to 3 (a leader and two that follow it);</li>
 * <li>slow and atmospheric - it flies (like the allay) at a slow speed, bobs, its leaves sway, fireflies drift.</li>
 * </ul>
 * Values: 8 health, bump 2.
 */
public class LanternSlime extends PathfinderMob {
    public static final int MAX_FOLLOWERS = 2;
    public static final double SWARM_RANGE = 12.0;
    public static final int ANGER_TICKS = 400;
    /** Entity event: it bumps into someone (squash-and-lunge animation on the client). */
    public static final byte EVENT_BUMP = 4;

    public final AnimationState hoverAnimationState = new AnimationState();
    public final AnimationState bumpAnimationState = new AnimationState();
    private LanternSlime leader;
    private int followers;
    private BlockPos lightPos;
    private int angerUntil;

    public LanternSlime(EntityType<? extends LanternSlime> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl<>(this, 20, true);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.0)
                .add(Attributes.FLYING_SPEED, 0.12)
                .add(Attributes.MOVEMENT_SPEED, 0.1)
                .add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    /** Flying like the allay. */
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
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 2.5, true));
        goalSelector.addGoal(3, new SwarmFollowGoal(this));
        goalSelector.addGoal(5, new LanternWanderGoal(this));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        // Neutral: only whoever hurts it becomes its target, and it calls the Lantern Slimes around it (like bees).
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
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
            hoverAnimationState.startIfStopped(tickCount);
            if (getRandom().nextInt(12) == 0) {
                level().addParticle(ParticleTypes.FIREFLY, getRandomX(1.5), getY() + getRandom().nextDouble() * 1.2,
                        getRandomZ(1.5), 0.0, 0.0, 0.0);
            }
            return;
        }
        if (getTarget() != null && tickCount > angerUntil) {
            setTarget(null);
        }
        if ((tickCount + getId()) % 4 == 0) {
            updateLight();
        }
        if ((tickCount + getId()) % 20 == 0) {
            updateSwarm();
        }
    }

    // ------------------------------------------------------------------ light

    /** The block the light sits in: the middle of the shell. */
    private BlockPos lightTarget() {
        return BlockPos.containing(getX(), getY() + 0.45, getZ());
    }

    private void updateLight() {
        BlockPos want = lightTarget();
        if (want.equals(lightPos) && level().getBlockState(want).is(LanternSlimes.lanternLight)) {
            return;
        }
        clearLight();
        BlockState state = level().getBlockState(want);
        if (state.isAir()) {
            level().setBlock(want, LanternSlimes.lanternLight.defaultBlockState(), 3);
            lightPos = want;
        } else if (state.is(LanternSlimes.lanternLight)) {
            lightPos = want;            // a swarm mate's light: share it
        }
    }

    /** Removes the light unless a swarm mate still uses the same block. */
    private void clearLight() {
        BlockPos old = lightPos;
        lightPos = null;
        if (old != null && level().getBlockState(old).is(LanternSlimes.lanternLight) && !claimsLight(level(), old)) {
            level().removeBlock(old, false);
        }
    }

    /** Whether any Lantern Slime near the position uses the light block there. */
    public static boolean claimsLight(Level level, BlockPos pos) {
        return !level.getEntitiesOfClass(LanternSlime.class, new AABB(pos).inflate(2.0),
                slime -> slime.isAlive() && pos.equals(slime.lightPos)).isEmpty();
    }

    /** The light block this slime uses at the moment (null when it has none). */
    public BlockPos lightPos() {
        return lightPos;
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        // Killed or removed: take the light away now. Unloaded with its chunk: leave it, the block checks itself.
        if (!level().isClientSide() && (reason == RemovalReason.KILLED || reason == RemovalReason.DISCARDED)) {
            clearLight();
        }
        leaveSwarm();
        super.remove(reason);
    }

    // ------------------------------------------------------------------ swarm

    public boolean isFollower() {
        return leader != null;
    }

    public LanternSlime swarmLeader() {
        return leader;
    }

    public int followerCount() {
        return followers;
    }

    /** Leader and followers together. */
    public int swarmSize() {
        return leader != null ? leader.followers + 1 : followers + 1;
    }

    /** This follower's own place near its leader: around it at its own angle, a little higher or lower. */
    public Vec3 swarmPlace() {
        if (leader == null) {
            return position();
        }
        float angle = (getId() * 137.5F) * Mth.DEG_TO_RAD;
        return leader.position().add(Mth.cos(angle) * 1.6, ((getId() % 3) - 1) * 0.5, Mth.sin(angle) * 1.6);
    }

    private void updateSwarm() {
        if (leader != null && (!leader.isAlive() || leader.isRemoved() || distanceToSqr(leader) > 4 * SWARM_RANGE
                * SWARM_RANGE)) {
            leaveSwarm();
        }
        if (leader != null || followers > 0) {
            return;
        }
        List<LanternSlime> near = level().getEntitiesOfClass(LanternSlime.class, getBoundingBox().inflate(SWARM_RANGE),
                other -> other != this && other.isAlive() && other.leader == null && other.followers < MAX_FOLLOWERS);
        LanternSlime best = null;
        for (LanternSlime other : near) {        // prefer a swarm that already exists, then the nearest loner
            if (best == null || (other.followers > 0 && best.followers == 0)
                    || (other.followers > 0) == (best.followers > 0) && distanceToSqr(other) < distanceToSqr(best)) {
                best = other;
            }
        }
        if (best != null) {
            leader = best;
            best.followers++;
        }
    }

    private void leaveSwarm() {
        if (leader != null) {
            leader.followers = Math.max(0, leader.followers - 1);
            leader = null;
        }
    }

    // ------------------------------------------------------------------ fighting back

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        level.broadcastEntityEvent(this, EVENT_BUMP);
        playSound(SoundEvents.SLIME_ATTACK, 0.6F, 1.6F);
        return super.doHurtTarget(level, target);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_BUMP) {
            bumpAnimationState.start(tickCount);
        } else {
            super.handleEntityEvent(id);
        }
    }

    // ------------------------------------------------------------------ sounds

    /** Atmospheric: the soft hum of the vanilla firefly bush. */
    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.FIREFLY_BUSH_IDLE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.SLIME_HURT_SMALL;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SLIME_DEATH_SMALL;
    }

    @Override
    protected float getSoundVolume() {
        return 0.5F;
    }
}
