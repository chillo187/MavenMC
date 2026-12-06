package net.mavenmc.weapons;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Longbow (spec section 3): about 1.5× the draw time of a bow, arrows +25 % faster (range) and +25 % damage.
 * The draw time is stretched by handing the vanilla bow logic a proportionally shorter use time.
 */
public class LongbowItem extends TieredBowItem {
    public static final float DRAW_TIME = 1.5F;
    public static final float EXTRA_DAMAGE = 1.25F;
    public static final float EXTRA_SPEED = 1.25F;

    public LongbowItem(RangedTier tier, Properties properties) {
        super(tier, EXTRA_DAMAGE, properties);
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
        super.shootProjectile(shooter, projectile, index, velocity * EXTRA_SPEED, inaccuracy, angle, target);
    }
}
