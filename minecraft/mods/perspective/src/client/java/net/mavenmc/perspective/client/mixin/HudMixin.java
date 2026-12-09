package net.mavenmc.perspective.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.mavenmc.perspective.client.OwnCamera;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Shows the crosshair in our views. Mixin justification: Fabric's HUD registry can replace the crosshair element
 * but not vanilla's own "first person only" check inside it.
 */
@Mixin(Hud.class)
abstract class HudMixin {
    @ModifyExpressionValue(method = "extractCrosshair", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/CameraType;isFirstPerson()Z"))
    private boolean truePerspective$crosshair(boolean firstPerson) {
        return firstPerson || OwnCamera.active();
    }
}
