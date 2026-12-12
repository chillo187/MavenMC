package net.mavenmc.portals.client.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.mavenmc.portals.client.view.PortalView;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Portal view feasibility test: draws the second picture (the other end of a portal) before the level picture, into an
 * own render target. Needed as a Mixin: Fabric API has no hook to draw the level a second time or to redirect the
 * level's render target.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererViewMixin {
    @Inject(method = "renderLevel", at = @At("HEAD"), cancellable = true)
    private void truePortals$portalView(CallbackInfo ci) {
        if (PortalView.beforeLevel((GameRenderer) (Object) this)) {
            ci.cancel();
        }
    }

    /** While the second picture is drawn, the level goes into the portal's render target. */
    @Inject(method = "mainRenderTarget", at = @At("HEAD"), cancellable = true)
    private void truePortals$swapTarget(CallbackInfoReturnable<RenderTarget> cir) {
        RenderTarget swapped = PortalView.swappedTarget();
        if (swapped != null) {
            cir.setReturnValue(swapped);
        }
    }

    /** No hand and held item in the picture behind the portal. */
    @Inject(method = "render3dHud", at = @At("HEAD"), cancellable = true)
    private void truePortals$noHandInView(CallbackInfo ci) {
        if (PortalView.rendering()) {
            ci.cancel();
        }
    }
}
