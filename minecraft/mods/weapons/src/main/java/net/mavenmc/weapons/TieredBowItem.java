package net.mavenmc.weapons;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A bow of a handle tier: arrows deal {@link RangedTier#damage()} times the damage. */
public class TieredBowItem extends BowItem {
    private final RangedTier tier;
    private final float damage;

    public TieredBowItem(RangedTier tier, float extraDamage, Properties properties) {
        super(properties);
        this.tier = tier;
        this.damage = tier.damage() * extraDamage;
    }

    public RangedTier tier() {
        return tier;
    }

    /** Draw time compared to the vanilla bow (1 = 20 ticks to full power); the longbow overrides it. */
    public float drawTime() {
        return 1.0F;
    }

    /** Arrow damage multiplier (tier, and +25 % for longbows). */
    public float damageMultiplier() {
        return damage;
    }

    @Override
    protected Projectile createProjectile(Level level, LivingEntity shooter, ItemStack weapon, ItemStack ammo, boolean crit) {
        Projectile projectile = super.createProjectile(level, shooter, weapon, ammo, crit);
        if (projectile instanceof AbstractArrow arrow) {
            // AbstractArrow has no base-damage getter in 26.3; every vanilla arrow starts at 2.0.
            arrow.setBaseDamage(RangedTier.ARROW_BASE_DAMAGE * damage);
        }
        return projectile;
    }
}
