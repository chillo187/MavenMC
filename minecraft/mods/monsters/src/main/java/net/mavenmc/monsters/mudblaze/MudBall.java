package net.mavenmc.monsters.mudblaze;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * The Mud Blaze's ball of mud: thrown in an arc like the vanilla snowball (same projectile base), it hurts what it
 * hits and slows it down (mud sticks to you). It breaks into mud crumbs; it never changes blocks.
 */
public class MudBall extends ThrowableItemProjectile {
    public static final float DAMAGE = 4.0F;
    /** Slowness II for 3 s. */
    public static final int SLOW_TICKS = 60;
    public static final int SLOW_AMPLIFIER = 1;
    private static final byte EVENT_BREAK = 3;

    public MudBall(EntityType<? extends MudBall> type, Level level) {
        super(type, level);
    }

    public MudBall(Level level, LivingEntity owner, ItemStack stack) {
        super(MudBlazes.MUD_BALL, owner, level, stack);
    }

    @Override
    protected Item getDefaultItem() {
        return MudBlazes.mudBall;
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        if (level() instanceof ServerLevel server
                && target.hurtServer(server, damageSources().thrown(this, getOwner()), DAMAGE)
                && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SLOW_TICKS, SLOW_AMPLIFIER), getOwner());
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide()) {
            playSound(SoundEvents.MUD_BREAK, 1.0F, 0.8F + random.nextFloat() * 0.3F);
            level().broadcastEntityEvent(this, EVENT_BREAK);
            discard();
        }
    }

    /** Breaks into crumbs of the ball and of mud (vanilla particles, like the snowball's). */
    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_BREAK) {
            for (int i = 0; i < 10; i++) {
                level().addParticle(i % 2 == 0 ? new ItemParticleOption(ParticleTypes.ITEM, getDefaultItem())
                        : new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MUD.defaultBlockState()),
                        getX(), getY(), getZ(), (random.nextDouble() - 0.5) * 0.1, random.nextDouble() * 0.1,
                        (random.nextDouble() - 0.5) * 0.1);
            }
        } else {
            super.handleEntityEvent(id);
        }
    }
}
