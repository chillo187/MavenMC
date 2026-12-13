package net.mavenmc.enchanting.mixin;

import java.util.Optional;
import net.mavenmc.enchanting.effect.TrueEnchantments;
import net.mavenmc.enchanting.grind.Disenchanting;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Grindstone disenchanting (spec 3.3, after Grind Enchantments): an enchanted stack plus a plain book shows the
 * enchanted book as result; shift-clicking it is refused when the player cannot pay. Why a mixin: the result
 * is computed in private grindstone code (also used for the Curse of Irreparability); Fabric API has no grindstone hook.
 */
@Mixin(GrindstoneMenu.class)
abstract class GrindstoneMenuMixin {
    @Shadow
    @Final
    private Container repairSlots;

    @Inject(method = "computeResult", at = @At("HEAD"), cancellable = true)
    private void trueEnchanting$disenchantResult(ItemStack input, ItemStack additional, CallbackInfoReturnable<ItemStack> cir) {
        Disenchanting.plan(input, additional).ifPresent(plan -> cir.setReturnValue(plan.result()));
        // Curse of Irreparability (spec 3.5 #22): two items are not combined (that would repair them).
        if (!cir.isCancelled() && !input.isEmpty() && !additional.isEmpty()
                && (TrueEnchantments.level(input, TrueEnchantments.IRREPARABILITY) > 0
                || TrueEnchantments.level(additional, TrueEnchantments.IRREPARABILITY) > 0)) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void trueEnchanting$payBeforeShiftClick(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
        if (index != GrindstoneMenu.RESULT_SLOT) {
            return;
        }
        Optional<Disenchanting.Plan> plan = Disenchanting.plan(repairSlots.getItem(0), repairSlots.getItem(1));
        if (plan.isPresent() && !Disenchanting.affordable(plan.get(), player)) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }
}
