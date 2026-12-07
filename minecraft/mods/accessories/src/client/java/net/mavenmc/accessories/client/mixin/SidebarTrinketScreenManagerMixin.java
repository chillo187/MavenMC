package net.mavenmc.accessories.client.mixin;

import net.mavenmc.accessories.client.AccessorySidebar;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin justification (owner request 2026-12-07): True Accessories draws the sidebar itself in the style of the
 * Accessories mod and folds it with a button ({@link AccessorySidebar}). Trinkets' own frame is therefore never drawn,
 * its slot decorations only while the sidebar is open, and its click area is our panel (so clicks on the panel
 * border do not count as "outside the inventory"). Checked against the bundled jar; {@code defaultRequire = 1}.
 */
@Mixin(targets = "eu.pb4.trinkets.impl.client.slot.sidebar.SidebarTrinketScreenManager")
public abstract class SidebarTrinketScreenManagerMixin {
    @Inject(method = "drawBackground", at = @At("HEAD"), cancellable = true)
    private void trueAccessories$ownFrame(CallbackInfo ci) {
        ci.cancel();
    }

    @Inject(method = "drawForeground", at = @At("HEAD"), cancellable = true)
    private void trueAccessories$hideDecorations(CallbackInfo ci) {
        if (!AccessorySidebar.isOpen()) {
            ci.cancel();
        }
    }

    @Inject(method = "isClickInsideTrinketBounds", at = @At("HEAD"), cancellable = true)
    private void trueAccessories$panelBounds(@org.spongepowered.asm.mixin.injection.Coerce Object screen, double x,
            double y, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(screen instanceof AbstractContainerScreen<?> container
                && AccessorySidebar.isInsidePanel(container, x, y));
    }
}
