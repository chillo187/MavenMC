package net.mavenmc.monsters.frilllizard;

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
 * The Frill Lizard's spit (owner 2026-12-13): whoever it hits is poisoned and blinded for 20 s. It flies as a green
 * glob (the vanilla slime ball item) and bursts into vanilla spit particles; it never changes blocks.
 */
public class LizardSpit extends ThrowableItemProjectile {
    public static final float DAMAGE = 1.0F;
    public static final int EFFECT_TICKS = 400;
    private static final byte EVENT_BURST = 3;

    public LizardSpit(EntityType<? extends LizardSpit> type, Level level) {
        super(type, level);
    }

    public LizardSpit(Level level, LivingEntity owner) {
        super(FrillLizards.LIZARD_SPIT, owner, level, new ItemStack(Items.SLIME_BALL));
    }

    @Override
    protected Item getDefaultItem() {
        return Items.SLIME_BALL;
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        if (level() instanceof ServerLevel server && target != getOwner()) {
            target.hurtServer(server, damageSources().thrown(this, getOwner()), DAMAGE);
            if (target instanceof LivingEntity living) {
                living.addEffect(new MobEffectInstance(MobEffects.POISON, EFFECT_TICKS, 0), getOwner());
                living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, EFFECT_TICKS, 0), getOwner());
            }
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide()) {
            level().broadcastEntityEvent(this, EVENT_BURST);
            discard();
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_BURST) {
            for (int i = 0; i < 8; i++) {
                level().addParticle(ParticleTypes.SPIT, getX(), getY(), getZ(), (random.nextDouble() - 0.5) * 0.1,
                        random.nextDouble() * 0.1, (random.nextDouble() - 0.5) * 0.1);
            }
        } else {
            super.handleEntityEvent(id);
        }
    }
}
