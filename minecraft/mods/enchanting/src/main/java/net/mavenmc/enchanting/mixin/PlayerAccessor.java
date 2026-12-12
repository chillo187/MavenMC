package net.mavenmc.enchanting.mixin;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Sets the player's enchanting seed for the reroll (spec 3.2). Vanilla only changes it after an enchantment
 * ({@code onEnchantmentPerformed}), which also takes levels; there is no public setter.
 */
@Mixin(Player.class)
public interface PlayerAccessor {
    @Accessor("enchantmentSeed")
    void trueEnchanting$setEnchantmentSeed(int seed);
}
