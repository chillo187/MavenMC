package net.mavenmc.portals.client.mixin;

import net.mavenmc.portals.client.view.PortalView;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Portal view feasibility test: the section graph follows only the main camera. Needed as a Mixin (see above). */
@Mixin(SectionOcclusionGraph.class)
public abstract class SectionOcclusionGraphViewMixin {
    @Inject(method = "update", at = @At("HEAD"), cancellable = true)
    private void truePortals$noGraphUpdateInView(CallbackInfo ci) {
        if (PortalView.rendering()) {
            ci.cancel();
        }
    }
}
