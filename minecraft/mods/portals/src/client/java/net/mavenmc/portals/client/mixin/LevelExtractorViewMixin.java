package net.mavenmc.portals.client.mixin;

import net.mavenmc.portals.client.view.PortalView;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.SectionUpdateTracker;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.extract.LevelExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Portal view: remembers which render sections need a (re)build. Vanilla only builds sections the player can see, so
 * the area behind the other portal would stay empty; the portal view builds those itself. Needed as a Mixin: the
 * tracker is a private field without a getter.
 */
@Mixin(LevelExtractor.class)
public abstract class LevelExtractorViewMixin {
    @Shadow
    private SectionUpdateTracker sectionUpdateTracker;

    @Inject(method = "extract", at = @At("HEAD"))
    private void truePortals$rememberTracker(DeltaTracker delta, Camera camera, float partial, CallbackInfo ci) {
        PortalView.rememberExtraction((LevelExtractor) (Object) this, sectionUpdateTracker, partial);
    }
}
