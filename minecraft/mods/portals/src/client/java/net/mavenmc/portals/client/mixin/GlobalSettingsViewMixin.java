package net.mavenmc.portals.client.mixin;

import net.mavenmc.portals.client.view.PortalView;
import net.minecraft.client.renderer.GlobalSettingsUniform;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Portal view feasibility test: remembers this frame's global shader settings, so the picture behind a portal can use
 * the same settings with its own camera position (terrain is placed relative to it). Needed as a Mixin: the values are
 * only passed to this method.
 */
@Mixin(GlobalSettingsUniform.class)
public abstract class GlobalSettingsViewMixin {
    @Inject(method = "update", at = @At("HEAD"))
    private void truePortals$remember(int width, int height, double glint, long gameTime, float partial, int blur, Vec3 camera,
                                      boolean rgss, CallbackInfo ci) {
        PortalView.rememberGlobals((GlobalSettingsUniform) (Object) this, width, height, glint, gameTime, partial, blur, rgss);
    }
}
