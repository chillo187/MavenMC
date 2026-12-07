package net.mavenmc.accessories.client.mixin;

import net.mavenmc.accessories.client.AccessorySidebar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin justification (owner request 2026-12-07): the accessory sidebar folds out with a button at the player
 * preview. Trinkets Updated always shows its sidebar and has no option or API to fold it, so its frame and the slot
 * decorations are not drawn while the sidebar is folded in (the slots themselves are deactivated by
 * {@link SurvivalTrinketSlotMixin}). Targets checked against the bundled 26.3 jar; {@code defaultRequire = 1}.
 */
@Mixin(targets = "eu.pb4.trinkets.impl.client.slot.sidebar.SidebarTrinketScreenManager")
public abstract class SidebarTrinketScreenManagerMixin {
    @Inject(method = "drawBackground", at = @At("HEAD"), cancellable = true)
    private void trueAccessories$hideFrame(CallbackInfo ci) {
        if (!AccessorySidebar.isOpen()) {
            ci.cancel();
        }
    }

    @Inject(method = "drawForeground", at = @At("HEAD"), cancellable = true)
    private void trueAccessories$hideDecorations(CallbackInfo ci) {
        if (!AccessorySidebar.isOpen()) {
            ci.cancel();
        }
    }
}
