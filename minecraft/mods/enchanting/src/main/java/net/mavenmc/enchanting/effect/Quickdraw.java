package net.mavenmc.enchanting.effect;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Quickdraw (spec 3.5 #7): the bow counts each tick of drawing as 15 % more per level, so full power comes
 * sooner; the damage at full power stays vanilla. Used by the server (arrow power) and the client (bow pull
 * animation and zoom), so both match.
 */
public final class Quickdraw {
    public static final float SPEED_PER_LEVEL = 0.15f;

    private Quickdraw() {
    }

    /** The drawing ticks as the bow counts them. */
    public static int ticks(LivingEntity user, ItemStack bow, int ticks) {
        return scaled(ticks, TrueEnchantments.level(user.level().registryAccess(), TrueEnchantments.QUICKDRAW, bow));
    }

    public static int scaled(int ticks, int level) {
        if (level <= 0 || ticks <= 0) {
            return ticks;
        }
        return (int) Math.ceil(ticks * (1.0f + SPEED_PER_LEVEL * level));
    }
}
