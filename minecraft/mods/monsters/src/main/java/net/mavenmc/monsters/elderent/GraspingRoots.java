package net.mavenmc.monsters.elderent;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Roots of the Elder Ent breaking out of the ground at a player's feet (owner 2026-12-13: it binds them with roots):
 * 4 damage when they break out, the player is held fast for 3 s and takes 2 damage a second, then the roots sink back.
 * They cannot be hurt; they are not saved with the world.
 */
public class GraspingRoots extends Mob {
    public static final int GRIP_TICKS = 60;
    public static final float BREAK_OUT_DAMAGE = 4.0F;
    public static final float SQUEEZE_DAMAGE = 2.0F;
    static final double HOLD_RANGE = 1.5;

    private ElderEnt owner;
    private LivingEntity held;
    private int age;

    public GraspingRoots(EntityType<? extends GraspingRoots> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    /** Breaks out at the target's feet: damage, and they are held. */
    public void grip(ElderEnt owner, LivingEntity target) {
        this.owner = owner;
        this.held = target;
        if (level() instanceof ServerLevel server) {
            target.hurtServer(server, source(), BREAK_OUT_DAMAGE);
            // The roots close around the target: cancel the knockback of the break-out hit, which would otherwise
            // throw it out of the roots' reach before they could hold it.
            hold(target);
            playSound(SoundEvents.ROOTS_BREAK, 2.0F, 0.5F);
            BlockState ground = server.getBlockState(BlockPos.containing(position()).below());
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,
                    ground.isAir() ? Blocks.DIRT.defaultBlockState() : ground), getX(), getY() + 0.2, getZ(), 30,
                    0.6, 0.3, 0.6, 0.2);
        }
    }

    private DamageSource source() {
        return owner != null ? damageSources().mobAttack(owner) : damageSources().magic();
    }

    /** Ticks since the roots broke out (the renderer lets them rise and sink). */
    public int age() {
        return age;
    }

    @Override
    public void tick() {
        super.tick();
        age++;
        setDeltaMovement(0.0, 0.0, 0.0);
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        if (age >= GRIP_TICKS) {
            discard();
            return;
        }
        if (held != null && held.isAlive() && held.distanceToSqr(this) < HOLD_RANGE * HOLD_RANGE) {
            hold(held);
            if (age % 20 == 0) {
                held.hurtServer(server, source(), SQUEEZE_DAMAGE);
            }
        }
    }

    /** The player it holds (for tests). */
    public LivingEntity held() {
        return held;
    }

    private static void hold(LivingEntity target) {
        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 5, 255, false, false));
        target.setDeltaMovement(0.0, Math.min(0.0, target.getDeltaMovement().y), 0.0);
        target.needsSync = true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }
}
