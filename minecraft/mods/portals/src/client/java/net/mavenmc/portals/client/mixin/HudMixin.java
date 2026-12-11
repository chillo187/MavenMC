package net.mavenmc.portals.client.mixin;

import net.mavenmc.portals.client.ClientPortalColor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Portal screen effect in the portal's colour (TP4b). Vanilla always draws the purple portal texture; Fabric API has no
 * hook for this overlay, so a mixin swaps the block state whose texture is drawn (hook point as in Colored Nether
 * Portals for 26.3).
 */
@Mixin(Hud.class)
public abstract class HudMixin {
    @Inject(method = "extractPortalOverlay", at = @At("HEAD"))
    private void truePortals$findColor(GuiGraphicsExtractor graphics, float alpha, CallbackInfo ci) {
        ClientPortalColor.update(Minecraft.getInstance());
    }

    @ModifyArg(method = "extractPortalOverlay", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/block/BlockStateModelSet;getParticleMaterial(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/client/resources/model/sprite/Material$Baked;"))
    private BlockState truePortals$coloredState(BlockState vanilla) {
        return ClientPortalColor.coloredPortal(vanilla);
    }
}
