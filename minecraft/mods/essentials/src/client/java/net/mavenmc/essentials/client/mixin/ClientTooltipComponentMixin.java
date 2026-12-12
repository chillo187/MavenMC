package net.mavenmc.essentials.client.mixin;

import net.mavenmc.essentials.client.food.FoodTooltip;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin justification: the food values (package G1, as AppleSkin) travel as a text line through the tooltip, so they
 * sit after every other line; vanilla turns each line into a text component here, which is replaced by the drawing.
 */
@Mixin(ClientTooltipComponent.class)
public interface ClientTooltipComponentMixin {
    @Inject(method = "create(Lnet/minecraft/util/FormattedCharSequence;)Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipComponent;",
            at = @At("HEAD"), cancellable = true)
    private static void trueEssentials$foodLine(FormattedCharSequence text, CallbackInfoReturnable<ClientTooltipComponent> cir) {
        if (text instanceof FoodTooltip.Line line) {
            cir.setReturnValue(line.overlay);
        }
    }
}
