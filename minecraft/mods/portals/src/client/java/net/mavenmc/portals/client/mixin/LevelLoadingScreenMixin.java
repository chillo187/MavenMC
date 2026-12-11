package net.mavenmc.portals.client.mixin;

import net.mavenmc.portals.client.ClientPortalColor;
import net.mavenmc.portals.color.PortalColor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Loading screen after a nether portal in the portal's colour (TP4b). Vanilla caches the purple sprite in a private
 * method without a hook, so a mixin returns the coloured sprite instead; for the vanilla colour nothing changes.
 */
@Mixin(LevelLoadingScreen.class)
public abstract class LevelLoadingScreenMixin {
    @Inject(method = "getNetherPortalSprite", at = @At("HEAD"), cancellable = true)
    private void truePortals$coloredSprite(CallbackInfoReturnable<TextureAtlasSprite> cir) {
        if (ClientPortalColor.current() != PortalColor.VANILLA) {
            cir.setReturnValue(ClientPortalColor.sprite());
        }
    }
}
