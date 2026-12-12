package net.mavenmc.portals.client.mixin;

import net.mavenmc.portals.client.view.PortalView;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Portal view feasibility test: while the other end is drawn, the level renderer neither compiles sections nor moves its
 * section graph – that stays the main camera's job. Needed as a Mixin: both happen inside the level render.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererViewMixin {
    @Inject(method = "compileSections", at = @At("HEAD"), cancellable = true)
    private void truePortals$noCompileInView(CallbackInfo ci) {
        if (PortalView.rendering()) {
            ci.cancel();
        }
    }
}
