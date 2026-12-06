package net.mavenmc.weapons;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Longbow (spec section 3, values of the "Longbow" mod, owner decision 2026-12-06): 2.25× the draw time of a bow
 * (45 ticks), arrows 50 % faster (range) and four times as accurate, +25 % damage. The draw time is stretched by
 * handing the vanilla bow logic a proportionally shorter use time.
 */
public class LongbowItem extends TieredBowItem {
    public static final float DRAW_TIME = 2.25F;
    public static final float EXTRA_DAMAGE = 1.25F;
    public static final float EXTRA_SPEED = 1.5F;
    /** Spread compared to a bow (the Longbow mod shoots with 0.25 instead of vanilla's 1.0). */
    public static final float SPREAD = 0.25F;

    public LongbowItem(RangedTier tier, Properties properties) {
        super(tier, EXTRA_DAMAGE, properties);
    }

    @Override
    public float drawTime() {
        return DRAW_TIME;
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        int duration = getUseDuration(stack, entity);
        int used = duration - timeLeft;
        return super.releaseUsing(stack, level, entity, duration - Math.round(used / DRAW_TIME));
    }

    @Override
    protected void shootProjectile(LivingEntity shooter, Projectile projectile, int index, float velocity, float inaccuracy,
            float angle, LivingEntity target) {
        super.shootProjectile(shooter, projectile, index, velocity * EXTRA_SPEED, inaccuracy * SPREAD, angle, target);
    }
}
