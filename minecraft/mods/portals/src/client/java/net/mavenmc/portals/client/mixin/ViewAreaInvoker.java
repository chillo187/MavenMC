package net.mavenmc.portals.client.mixin;

import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Portal view: looks up the render section at a section position (protected in vanilla). */
@Mixin(ViewArea.class)
public interface ViewAreaInvoker {
    @Invoker("getRenderSection")
    SectionRenderDispatcher.RenderSection truePortals$getRenderSection(long sectionNode);
}
