package net.mavenmc.weapons;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A crossbow of a handle tier: arrows deal {@link RangedTier#damage()} times the damage. */
public class TieredCrossbowItem extends CrossbowItem {
    private final RangedTier tier;

    public TieredCrossbowItem(RangedTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public RangedTier tier() {
        return tier;
    }

    @Override
    protected Projectile createProjectile(Level level, LivingEntity shooter, ItemStack weapon, ItemStack ammo, boolean crit) {
        Projectile projectile = super.createProjectile(level, shooter, weapon, ammo, crit);
        if (projectile instanceof AbstractArrow arrow) {
            // AbstractArrow has no base-damage getter in 26.3; every vanilla arrow starts at 2.0.
            arrow.setBaseDamage(RangedTier.ARROW_BASE_DAMAGE * tier.damage());
        }
        return projectile;
    }
}
