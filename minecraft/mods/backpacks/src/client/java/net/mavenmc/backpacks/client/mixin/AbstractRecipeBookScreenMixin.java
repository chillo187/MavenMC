package net.mavenmc.backpacks.client.mixin;

import net.mavenmc.backpacks.client.BackpackPanelClient;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin justification: a click on the side panel (between its slots) lies outside the inventory window, and vanilla
 * would drop the carried item there. No Fabric hook exists for this check.
 */
@Mixin(AbstractRecipeBookScreen.class)
public abstract class AbstractRecipeBookScreenMixin {
    @Inject(method = "hasClickedOutside", at = @At("HEAD"), cancellable = true)
    private void trueBackpacks$panelIsInside(double mouseX, double mouseY, int left, int top, CallbackInfoReturnable<Boolean> cir) {
        if (BackpackPanelClient.isOverPanel(this, mouseX, mouseY)) {
            cir.setReturnValue(false);
        }
    }
}
