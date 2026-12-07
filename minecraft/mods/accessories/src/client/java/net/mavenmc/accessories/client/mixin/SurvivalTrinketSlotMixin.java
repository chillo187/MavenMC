package net.mavenmc.accessories.client.mixin;

import net.mavenmc.accessories.client.AccessorySidebar;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin justification: companion of {@link SidebarTrinketScreenManagerMixin} – while the sidebar is folded in, the
 * Trinkets slots of the survival inventory are inactive (not drawn, not clickable). Only on the client thread, so the
 * integrated server's copy of the menu is unaffected.
 */
@Mixin(targets = "eu.pb4.trinkets.impl.slots.SurvivalTrinketSlot")
public abstract class SurvivalTrinketSlotMixin {
    @Inject(method = "isActive", at = @At("HEAD"), cancellable = true)
    private void trueAccessories$foldedIn(CallbackInfoReturnable<Boolean> cir) {
        if (!AccessorySidebar.isOpen() && Minecraft.getInstance().isSameThread()) {
            cir.setReturnValue(false);
        }
    }
}
