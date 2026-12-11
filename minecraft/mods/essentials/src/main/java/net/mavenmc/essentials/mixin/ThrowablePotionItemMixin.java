package net.mavenmc.essentials.mixin;

import net.mavenmc.essentials.stacking.StackSizes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ThrowablePotionItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin justification: with stacked splash and lingering potions a short cooldown after each throw keeps them
 * balanced (as the reference mods do). It must start after the throw; Fabric's use event comes before vanilla's own
 * cooldown check and would block the throw itself.
 */
@Mixin(ThrowablePotionItem.class)
public abstract class ThrowablePotionItemMixin {
    @Inject(method = "use", at = @At("RETURN"))
    private void trueEssentials$throwCooldown(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        StackSizes.Values values = StackSizes.current();
        if (values.throwCooldown() > 0 && values.potions() > 1 && cir.getReturnValue().consumesAction()) {
            player.getCooldowns().addCooldown(((Item) (Object) this).getDefaultInstance(), values.throwCooldown());
        }
    }
}
