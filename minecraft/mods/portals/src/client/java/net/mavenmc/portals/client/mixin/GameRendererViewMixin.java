package net.mavenmc.portals.client.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.mavenmc.portals.client.view.PortalView;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Portal view feasibility test: draws the second picture (the other end of a portal) before the level picture, into an
 * own render target. Needed as a Mixin: Fabric API has no hook to draw the level a second time or to redirect the
 * level's render target.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererViewMixin {
    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void truePortals$portalView(CallbackInfo ci) {
        PortalView.beforeLevel((GameRenderer) (Object) this);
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

    /**
     * The level's final projection (with view bobbing, hurt tilt and the nausea/portal warp already in it): the main
     * picture's one is remembered to place the portal picture exactly on screen, the second picture's one gets its cut
     * behind the other portal. Without this the picture in the portal swayed against its frame while walking (owner's
     * test 2026-12-13). Needed as a Mixin: the matrix only exists inside this method.
     */
    @ModifyArg(method = "renderLevel", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ProjectionMatrixBuffer;getBuffer(Lorg/joml/Matrix4f;)Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;"),
            index = 0)
    private Matrix4f truePortals$levelProjection(Matrix4f projection) {
        return PortalView.levelProjection(projection);
    }
}
