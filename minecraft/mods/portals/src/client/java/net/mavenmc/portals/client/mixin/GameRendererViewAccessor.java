package net.mavenmc.portals.client.mixin;

import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Portal view: the picture behind a portal needs its own projection buffer. With one shared buffer the graphics card
 * may draw the main picture with the portal's (clipped) projection, because both are written in the same frame.
 */
@Mixin(GameRenderer.class)
public interface GameRendererViewAccessor {
    @Accessor("levelProjectionMatrixBuffer")
    ProjectionMatrixBuffer truePortals$levelProjectionMatrixBuffer();

    @Mutable
    @Accessor("levelProjectionMatrixBuffer")
    void truePortals$setLevelProjectionMatrixBuffer(ProjectionMatrixBuffer buffer);
}
