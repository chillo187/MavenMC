package net.mavenmc.monsters.elderent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Elder Ent (boss; owner concept sheet and description 2026-12-13): a giant stationary tree with an evil face.
 * Owner: its eyes and mouth work, it strikes at the player with its roots, it can also come at the player under
 * the ground - a trail runs along the ground towards them - and break out next to them and bind them with roots; its
 * weak spot is its face. Behaviour (attributes and details: own choice):
 * <ul>
 * <li>it never moves or turns; its eyes follow its target (ElderEntModel), it blinks, it roars with its mouth wide
 * open when it first notices a player;</li>
 * <li>root strike: a target within 9 blocks - the root nearest to them rises and slams down; whoever stands in that
 * direction within 9 blocks takes 10 damage and is thrown back (every 2.5 s);</li>
 * <li>roots under the ground: a target 6-28 blocks away - a trail of breaking ground runs towards them, roots break
 * out at their feet ({@link GraspingRoots}): 4 damage, held fast for 3 s, 2 damage a second (every 6 s, one at a
 * time);</li>
 * <li>weak spot: hits on its face (melee aimed at it, arrows that strike it) do 1.5 times the damage; hits on the
 * bark only a tenth;</li>
 * <li>boss bar; it never despawns.</li>
 * </ul>
 * Values: 300 health, armour 8, cannot be pushed or knocked back.
 */
public class ElderEnt extends Monster {
    public static final byte EVENT_ROAR = 10;
    /** Root strike events: this plus the root's index (0-7). */
    public static final byte EVENT_SLAM = 20;
    public static final int ROOTS = 8;
    /** Root angles from the front, degrees; the model's roots (tools/monsters/elder_ent.py). */
    static final float[] ROOT_ANGLES = {-157.5F, -112.5F, -67.5F, -22.5F, 22.5F, 67.5F, 112.5F, 157.5F};
    public static final double SLAM_RANGE = 9.0;
    public static final int SLAM_HIT_TICK = 12;
    public static final int SLAM_LENGTH = 24;
    static final int SLAM_COOLDOWN = 50;
    static final float SLAM_DAMAGE = 10.0F;
    static final double SLAM_CONE = Math.cos(Math.toRadians(40.0));
    public static final double BURROW_MIN = 6.0;
    public static final double BURROW_MAX = 28.0;
    static final int BURROW_COOLDOWN = 120;
    static final double BURROW_SPEED = 0.45;
    static final int BURROW_MAX_TICKS = 140;
    public static final float FACE_FACTOR = 1.5F;
    public static final float BARK_FACTOR = 0.1F;
    /** The face in blocks, relative to the tree's position and facing (model drawn at 3.2 blocks per 16 design
     * pixels: face x -6..6 px, height 15..27 px, front of the trunk at 9-11 px; owner 2026-12-14: bigger). */
    static final double FACE_HALF_WIDTH = 1.28;
    static final double FACE_BOTTOM = 2.9;
    static final double FACE_TOP = 5.5;
    static final double FACE_FRONT_MIN = 1.36;
    static final double FACE_FRONT_MAX = 2.72;

    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState roarAnimationState = new AnimationState();
    /** Client: the root that strikes, and when it started. */
    public int slamRoot = -1;
    public int slamStart;

    private final ServerBossEvent bossEvent = new ServerBossEvent(UUID.randomUUID(), getDisplayName(),
            BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
    private final List<Burrow> burrows = new ArrayList<>();
    private int slamCooldown;
    private int slamTicks;
    private int strikingRoot;
    private int burrowCooldown = 40;
    private boolean roared;

    /** A root travelling under the ground towards its target. */
    static final class Burrow {
        Vec3 pos;
        final LivingEntity target;
        int ticks;

        Burrow(Vec3 pos, LivingEntity target) {
            this.pos = pos;
            this.target = target;
        }
    }

    public ElderEnt(EntityType<? extends ElderEnt> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 300.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.ATTACK_DAMAGE, SLAM_DAMAGE)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    /** It never turns its trunk: only its eyes follow (the head's turn is read by the model). */
    @Override
    protected void tickHeadTurn(float yaw) {
        setYBodyRot(getYRot());
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity entity) {
        // rooted
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    // ------------------------------------------------------------------ attacks

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
        bossEvent.setProgress(getHealth() / getMaxHealth());
        if (slamCooldown > 0) {
            slamCooldown--;
        }
        if (burrowCooldown > 0) {
            burrowCooldown--;
        }
        LivingEntity target = getTarget();
        if (target != null && target.isAlive()) {
            if (!roared) {
                roar();
                roared = true;
            }
            double distance = horizontalDistance(target.position());
            if (slamTicks == 0 && slamCooldown <= 0 && distance <= SLAM_RANGE) {
                startSlam(target);
            } else if (burrowCooldown <= 0 && burrows.isEmpty() && distance >= BURROW_MIN && distance <= BURROW_MAX) {
                burrows.add(new Burrow(position().add(forward().scale(2.6)), target));
                burrowCooldown = BURROW_COOLDOWN;
                playSound(SoundEvents.ROOTS_BREAK, 2.0F, 0.6F);
            }
        } else {
            roared = false;
        }
        if (slamTicks > 0) {
            slamTicks++;
            if (slamTicks == SLAM_HIT_TICK) {
                slamHit(level);
            }
            if (slamTicks >= SLAM_LENGTH) {
                slamTicks = 0;
            }
        }
        burrows.removeIf(burrow -> tickBurrow(level, burrow));
    }

    /** Roars with its mouth wide open. */
    public void roar() {
        level().broadcastEntityEvent(this, EVENT_ROAR);
        playSound(SoundEvents.RAVAGER_ROAR, 3.0F, 0.5F);
    }

    /** The root nearest to the target rises and slams down towards them. */
    public void startSlam(LivingEntity target) {
        Vec3 to = target.position().subtract(position()).multiply(1.0, 0.0, 1.0).normalize();
        int best = 0;
        double bestDot = -2.0;
        for (int i = 0; i < ROOTS; i++) {
            double dot = rootDirection(i).dot(to);
            if (dot > bestDot) {
                bestDot = dot;
                best = i;
            }
        }
        strikingRoot = best;
        slamTicks = 1;
        slamCooldown = SLAM_COOLDOWN;
        level().broadcastEntityEvent(this, (byte) (EVENT_SLAM + best));
        playSound(SoundEvents.CREAKING_ATTACK, 2.0F, 0.5F);
    }

    private void slamHit(ServerLevel level) {
        Vec3 dir = rootDirection(strikingRoot);
        playSound(SoundEvents.WARDEN_ATTACK_IMPACT, 2.5F, 0.7F);
        for (double d = 3.0; d <= SLAM_RANGE; d += 1.0) {                // the ground cracks along the strike
            Vec3 p = position().add(dir.scale(d));
            BlockState ground = level.getBlockState(BlockPos.containing(p).below());
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,
                            ground.isAir() ? Blocks.DIRT.defaultBlockState() : ground),
                    p.x, p.y + 0.1, p.z, 10, 0.4, 0.1, 0.4, 0.15);
        }
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().inflate(SLAM_RANGE, 2.0, SLAM_RANGE), e -> e != this && e.isAlive())) {
            Vec3 to = victim.position().subtract(position()).multiply(1.0, 0.0, 1.0);
            double distance = to.length();
            if (distance > SLAM_RANGE + victim.getBbWidth() / 2.0 || distance < 1.0e-3
                    || to.normalize().dot(dir) < SLAM_CONE) {
                continue;
            }
            if (victim.hurtServer(level, damageSources().mobAttack(this), SLAM_DAMAGE)) {
                victim.setDeltaMovement(victim.getDeltaMovement().add(dir.x * 1.2, 0.5, dir.z * 1.2));
                victim.needsSync = true;
            }
        }
    }

    /** Moves an underground root one step; true when it is done (broke out or gave up). */
    private boolean tickBurrow(ServerLevel level, Burrow burrow) {
        burrow.ticks++;
        LivingEntity target = burrow.target;
        if (!target.isAlive() || target.isRemoved() || burrow.ticks > BURROW_MAX_TICKS
                || horizontalDistance(target.position()) > BURROW_MAX + 8.0) {
            return true;
        }
        Vec3 to = target.position().subtract(burrow.pos);
        Vec3 flat = new Vec3(to.x, 0.0, to.z);
        if (flat.length() <= 1.0) {
            GraspingRoots roots = new GraspingRoots(ElderEnts.GRASPING_ROOTS, level);
            roots.setPos(target.getX(), target.getY(), target.getZ());
            roots.grip(this, target);
            level.addFreshEntity(roots);
            return true;
        }
        Vec3 step = flat.normalize().scale(Math.min(BURROW_SPEED, flat.length()));
        burrow.pos = new Vec3(burrow.pos.x + step.x, target.getY(), burrow.pos.z + step.z);
        BlockState ground = level.getBlockState(BlockPos.containing(burrow.pos).below());
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,
                        ground.isAir() ? Blocks.DIRT.defaultBlockState() : ground),
                burrow.pos.x, burrow.pos.y + 0.1, burrow.pos.z, 6, 0.3, 0.05, 0.3, 0.1);
        if (burrow.ticks % 6 == 1) {
            level.playSound(null, burrow.pos.x, burrow.pos.y, burrow.pos.z, SoundEvents.ROOTED_DIRT_BREAK,
                    getSoundSource(), 1.0F, 0.7F);
        }
        return false;
    }

    /** The tree's front direction in the world. */
    public Vec3 forward() {
        double yaw = Math.toRadians(getYRot());
        return new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
    }

    /** The tree's left in the world (the model's +x). */
    Vec3 left() {
        double yaw = Math.toRadians(getYRot());
        return new Vec3(Math.cos(yaw), 0.0, Math.sin(yaw));
    }

    /** Direction of root i in the world (model: pivot at (-sin a, -cos a) * r in model x and z). */
    public Vec3 rootDirection(int i) {
        double a = Math.toRadians(ROOT_ANGLES[i]);
        return forward().scale(Math.cos(a)).add(left().scale(-Math.sin(a)));
    }

    private double horizontalDistance(Vec3 p) {
        double dx = p.x - getX();
        double dz = p.z - getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    // ------------------------------------------------------------------ weak spot

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurtServer(level, source, amount);
        }
        boolean face = hitsFace(source);
        if (!face) {
            playSound(SoundEvents.WOOD_HIT, 1.5F, 0.6F);
        }
        return super.hurtServer(level, source, amount * (face ? FACE_FACTOR : BARK_FACTOR));
    }

    /** Whether the hit lands on its face: an arrow or other missile in the face, or a blow aimed at it. */
    public boolean hitsFace(DamageSource source) {
        Entity direct = source.getDirectEntity();
        if (direct == null) {
            return false;
        }
        if (direct != source.getEntity() || !(direct instanceof LivingEntity attacker)) {
            return inFace(direct.position(), 0.6) || inFace(direct.position().subtract(direct.getDeltaMovement()), 0.6);
        }
        Vec3 eye = attacker.getEyePosition();
        Vec3 look = attacker.getViewVector(1.0F);
        for (double d = 0.0; d <= 7.0; d += 0.1) {
            Vec3 p = eye.add(look.scale(d));
            if (inFace(p, 0.15)) {
                return true;
            }
            if (getBoundingBox().contains(p)) {
                return false;
            }
        }
        return false;
    }

    /** Whether a point lies on the face (with a margin in blocks). */
    public boolean inFace(Vec3 p, double margin) {
        Vec3 v = p.subtract(position());
        double front = v.dot(forward());
        double side = Math.abs(v.dot(left()));
        return side <= FACE_HALF_WIDTH + margin && v.y >= FACE_BOTTOM - margin && v.y <= FACE_TOP + margin
                && front >= FACE_FRONT_MIN - margin && front <= FACE_FRONT_MAX + margin;
    }

    /** The middle of its face in the world (for tests). */
    public Vec3 faceCentre() {
        return position().add(forward().scale((FACE_FRONT_MIN + FACE_FRONT_MAX) / 2.0))
                .add(0.0, (FACE_BOTTOM + FACE_TOP) / 2.0, 0.0);
    }

    // ------------------------------------------------------------------ client, boss bar, the rest

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            idleAnimationState.startIfStopped(tickCount);
            if (roarAnimationState.isStarted() && roarAnimationState.getTimeInMillis(tickCount) > 2000L) {
                roarAnimationState.stop();
            }
            if (slamRoot >= 0 && tickCount - slamStart > SLAM_LENGTH) {
                slamRoot = -1;
            }
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_ROAR) {
            roarAnimationState.start(tickCount);
        } else if (id >= EVENT_SLAM && id < EVENT_SLAM + ROOTS) {
            slamRoot = id - EVENT_SLAM;
            slamStart = tickCount;
        } else {
            super.handleEntityEvent(id);
        }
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
    protected SoundEvent getAmbientSound() {
        return SoundEvents.CREAKING_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.CREAKING_HEART_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.CREAKING_DEATH;
    }
}
