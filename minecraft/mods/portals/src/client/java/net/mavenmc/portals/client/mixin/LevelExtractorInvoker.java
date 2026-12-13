package net.mavenmc.portals.client.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Portal view: collects the mobs, players and things a camera can see (private in vanilla), to draw the ones at the
 * other end of a portal in its picture.
 */
@Mixin(LevelExtractor.class)
public interface LevelExtractorInvoker {
    @Invoker("extractVisibleEntities")
    void truePortals$extractVisibleEntities(Camera camera, Frustum frustum, DeltaTracker delta, LevelRenderState state);
}
