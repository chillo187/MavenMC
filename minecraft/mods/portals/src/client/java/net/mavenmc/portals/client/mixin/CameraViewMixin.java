package net.mavenmc.portals.client.mixin;

import net.mavenmc.portals.client.view.PortalCamera;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Portal view feasibility test: the portal camera takes the player's view and is then moved to the other end, before
 * its frustum is built. Needed as a Mixin: the camera's position step is private.
 */
@Mixin(Camera.class)
public abstract class CameraViewMixin {
    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void truePortals$moveToOtherEnd(float partialTicks, CallbackInfo ci) {
        if ((Object) this instanceof PortalCamera portalCamera) {
            portalCamera.moveToTarget();
        }
    }
}
