package net.mavenmc.monsters.forestspider;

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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * The Forest Spider's thread: flies as the vanilla string item; what it hits takes 2 damage and is slowed (Slowness II
 * for 3 s, sticky thread); it breaks into bits of string. It never places cobwebs or changes blocks.
 */
public class SpiderThread extends ThrowableItemProjectile {
    public static final float DAMAGE = 2.0F;
    public static final int SLOW_TICKS = 60;
    public static final int SLOW_AMPLIFIER = 1;
    private static final byte EVENT_BREAK = 3;

    public SpiderThread(EntityType<? extends SpiderThread> type, Level level) {
        super(type, level);
    }

    public SpiderThread(Level level, LivingEntity owner, ItemStack stack) {
        super(ForestSpiders.SPIDER_THREAD, owner, level, stack);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.STRING;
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
            playSound(SoundEvents.SPIDER_STEP, 0.6F, 1.6F);
            level().broadcastEntityEvent(this, EVENT_BREAK);
            discard();
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_BREAK) {
            for (int i = 0; i < 8; i++) {
                level().addParticle(new ItemParticleOption(ParticleTypes.ITEM, Items.STRING), getX(), getY(), getZ(),
                        (random.nextDouble() - 0.5) * 0.1, random.nextDouble() * 0.1, (random.nextDouble() - 0.5) * 0.1);
            }
        } else {
            super.handleEntityEvent(id);
        }
    }
}
