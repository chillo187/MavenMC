package net.mavenmc.accessories.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.mavenmc.accessories.Ability;
import net.mavenmc.accessories.AccessoryAbilities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Mixin justification (Angler's Hat, owner decision 2026-12-08): +1 Luck of the Sea and +1 Lure while worn. Fishing
 * reads the enchantment levels only through these two methods and Fabric API has no event for it. Port of Artifacts'
 * {@code EnchantmentHelperMixin} (MIT): Lure counts 5 s per level and never goes above 25 (more breaks fishing).
 */
@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentHelperMixin {
    @ModifyReturnValue(method = "getFishingTimeReduction", at = @At("RETURN"))
    private static float trueAccessories$lure(float original, ServerLevel level, ItemStack rod, Entity fisher) {
        if (original > 25 || !(fisher instanceof LivingEntity living) || !AccessoryAbilities.has(living, Ability.FISHING)) {
            return original;
        }
        return Math.min(25, original + 5);
    }

    @ModifyReturnValue(method = "getFishingLuckBonus", at = @At("RETURN"))
    private static int trueAccessories$luckOfTheSea(int original, ServerLevel level, ItemStack rod, Entity fisher) {
        return fisher instanceof LivingEntity living && AccessoryAbilities.has(living, Ability.FISHING)
                ? original + 1 : original;
    }
}
