package net.mavenmc.monsters.nagaqueen;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Naga Queen (boss; owner concept sheet 2026-12-13, owner: like the Twilight Forest mod's Naga): a giant cobra
 * whose raised head and fore-body are this entity and whose body follows her as a chain of {@link NagaSegment}s.
 * As the Twilight Forest Naga does, she circles her target for a few seconds and then charges; her body hurts whoever
 * touches it; she gets shorter - and slower - as she loses health. Own choices (attributes, details):
 * <ul>
 * <li>circle: 3-5 s around the target, 7 blocks out; a target that comes within 3.5 blocks is bitten;</li>
 * <li>charge: she rears up and hisses (1 s), then shoots at the target (up to 2 s); a hit does 8 damage and throws
 * them far back; a wall ends the charge;</li>
 * <li>her body (up to 12 segments, at least 3): 4 damage on touch while she fights; every hit on a segment hurts
 * her;</li>
 * <li>boss bar; she never despawns.</li>
 * </ul>
 * Values: 200 health, armour 6, bite 8, speed 0.3 (fast; 25 % slower at the end), knockback resistance 0.8.
 */
public class NagaQueen extends Monster {
    public static final byte EVENT_HISS = 10;
    public static final byte EVENT_BITE = 11;
    public static final int MAX_SEGMENTS = 12;
    public static final int MIN_SEGMENTS = 3;
    /** Distance along her path from her head to the first segment and between segments, in blocks. */
    static final double FIRST_SEGMENT = 1.6;
    static final double SEGMENT_SPACING = 1.05;
    static final float SEGMENT_DAMAGE = 4.0F;
    private static final int PATH_POINTS = 600;

    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState hissAnimationState = new AnimationState();
    public final AnimationState biteAnimationState = new AnimationState();

    private final ServerBossEvent bossEvent = new ServerBossEvent(UUID.randomUUID(), getDisplayName(),
            BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.PROGRESS);
    /** Where her head has been, newest first (server): her body follows this path. */
    private final ArrayDeque<Vec3> path = new ArrayDeque<>();
    private final List<NagaSegment> segments = new ArrayList<>();

    public NagaQueen(EntityType<? extends NagaQueen> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 200.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.ATTACK_KNOCKBACK, 2.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new NagaAttackGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** As in the Twilight Forest: shorter and slower as she loses health. */
    public float speedFactor() {
        return 0.75F + 0.25F * getHealth() / getMaxHealth();
    }

    public int wantedSegments() {
        return Math.max(MIN_SEGMENTS, Mth.ceil(MAX_SEGMENTS * getHealth() / getMaxHealth()));
    }

    public List<NagaSegment> segments() {
        return segments;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            idleAnimationState.startIfStopped(tickCount);
            if (hissAnimationState.isStarted() && hissAnimationState.getTimeInMillis(tickCount) > 1000L) {
                hissAnimationState.stop();
            }
            if (biteAnimationState.isStarted() && biteAnimationState.getTimeInMillis(tickCount) > 600L) {
                biteAnimationState.stop();
            }
            return;
        }
        if (path.isEmpty() || path.peekFirst().distanceToSqr(position()) > 0.0025) {
            path.addFirst(position());
            while (path.size() > PATH_POINTS) {
                path.removeLast();
            }
        }
        updateSegments((ServerLevel) level());
    }

    /** Keeps the right number of segments and lays them along her path. */
    private void updateSegments(ServerLevel level) {
        segments.removeIf(Entity::isRemoved);
        int wanted = isAlive() ? wantedSegments() : 0;
        while (segments.size() > wanted) {
            segments.remove(segments.size() - 1).discard();
        }
        while (segments.size() < wanted) {
            NagaSegment segment = new NagaSegment(NagaQueens.NAGA_SEGMENT, level);
            segment.setOwner(this);
            Vec3 behind = position().subtract(Vec3.directionFromRotation(0.0F, yBodyRot).scale(
                    FIRST_SEGMENT + segments.size() * SEGMENT_SPACING));
            segment.setPos(behind);
            segments.add(segment);
            level.addFreshEntity(segment);
        }
        Vec3 back = Vec3.directionFromRotation(0.0F, yBodyRot).scale(-1.0);
        for (int i = 0; i < segments.size(); i++) {
            NagaSegment segment = segments.get(i);
            Vec3 at = pointOnPath(FIRST_SEGMENT + i * SEGMENT_SPACING, back);
            Vec3 ahead = pointOnPath(FIRST_SEGMENT + i * SEGMENT_SPACING - 0.5, back);
            float yaw = (float) (Mth.atan2(ahead.z - at.z, ahead.x - at.x) * Mth.RAD_TO_DEG) - 90.0F;
            segment.setPos(at);
            segment.setYRot(yaw);
            segment.setYBodyRot(yaw);
            segment.setYHeadRot(yaw);
            int fromTail = segments.size() - 1 - i;
            segment.setSegmentScale(fromTail >= 4 ? 1.0F : 0.6F + 0.1F * fromTail);   // tapering to the tail
            if (getTarget() != null && isAlive()) {
                for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                        segment.getBoundingBox().inflate(0.1), e -> e != this && !(e instanceof NagaSegment))) {
                    victim.hurtServer(level, damageSources().mobAttack(this), SEGMENT_DAMAGE);
                }
            }
        }
    }

    /** The point that far back along her path (straight behind her where the path is too short). */
    private Vec3 pointOnPath(double distance, Vec3 back) {
        Vec3 last = position();
        double left = Math.max(0.0, distance);
        Iterator<Vec3> it = path.iterator();
        while (it.hasNext()) {
            Vec3 next = it.next();
            double d = next.distanceTo(last);
            if (d >= left && d > 0.0) {
                return last.add(next.subtract(last).scale(left / d));
            }
            left -= d;
            last = next;
        }
        return last.add(back.scale(left));
    }

    /** Hiss before a charge: she rears up and opens her mouth (the clients play it). */
    public void hiss() {
        level().broadcastEntityEvent(this, EVENT_HISS);
        playSound(SoundEvents.ENDER_DRAGON_GROWL, 2.0F, 1.6F);
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        level.broadcastEntityEvent(this, EVENT_BITE);
        playSound(SoundEvents.EVOKER_FANGS_ATTACK, 1.5F, 0.6F);
        return super.doHurtTarget(level, target);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_HISS) {
            hissAnimationState.start(tickCount);
        } else if (id == EVENT_BITE) {
            biteAnimationState.start(tickCount);
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        bossEvent.setProgress(getHealth() / getMaxHealth());
    }

    @Override
    public void remove(RemovalReason reason) {
        for (NagaSegment segment : segments) {
            segment.discard();
        }
        segments.clear();
        super.remove(reason);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossEvent.removePlayer(player);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENDER_DRAGON_GROWL;
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.ENDER_DRAGON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENDER_DRAGON_DEATH;
    }
}
