package net.mavenmc.portals.client.mixin;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ViewArea;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Portal view: the grid of render sections, to pick the sections the portal camera sees. */
@Mixin(LevelRenderer.class)
public interface LevelRendererViewAccessor {
    @Accessor("viewArea")
    ViewArea truePortals$viewArea();
}
