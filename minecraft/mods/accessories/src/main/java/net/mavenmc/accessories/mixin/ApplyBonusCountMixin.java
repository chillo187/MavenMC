package net.mavenmc.accessories.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.mavenmc.accessories.Ability;
import net.mavenmc.accessories.AccessoryAbilities;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Mixin justification (Lucky Charm, owner decision 2026-12-09): +1 Fortune level while worn. Block loot reads the
 * Fortune level of the tool only here and Fabric API has no event for it. Port of Artifacts'
 * {@code ApplyBonusCountMixin} (MIT), limited to Fortune.
 */
@Mixin(ApplyBonusCount.class)
public abstract class ApplyBonusCountMixin {
    @Shadow
    @Final
    private Holder<Enchantment> enchantment;

    @ModifyExpressionValue(method = "run", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getItemEnchantmentLevel(Lnet/minecraft/core/Holder;Lnet/minecraft/world/item/ItemInstance;)I"))
    private int trueAccessories$fortune(int level, ItemStack stack, LootContext context) {
        Entity entity = context.getOptional(LootContextParams.THIS_ENTITY);
        return entity instanceof LivingEntity living && enchantment.is(Enchantments.FORTUNE)
                && AccessoryAbilities.has(living, Ability.FORTUNE) ? level + 1 : level;
    }
}
