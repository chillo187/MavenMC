package net.mavenmc.portals.client.mixin;

import net.mavenmc.portals.client.view.PortalCamera;
import net.mavenmc.portals.client.view.PortalSeamless;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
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

    /**
     * Seamless passage: before the main camera takes the player's view for a picture, the player is moved to the other
     * end if his eye has reached a portal. Needed as a Mixin: it has to happen between the game's ticks, right before
     * the camera reads the player's place.
     */
    @Inject(method = "update", at = @At("HEAD"))
    private void truePortals$seamlessPassage(DeltaTracker delta, CallbackInfo ci) {
        if (!((Object) this instanceof PortalCamera) && (Object) this == Minecraft.getInstance().gameRenderer.mainCamera()) {
            PortalSeamless.beforeFrame((Camera) (Object) this, delta);
        }
    }
}
