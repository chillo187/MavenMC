package net.mavenmc.portals.client.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.GpuFormat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Portal view feasibility test: the main target's formats, so the portal's target matches the compiled pipelines. */
@Mixin(RenderTarget.class)
public interface RenderTargetAccessor {
    @Accessor("colorFormat")
    GpuFormat truePortals$colorFormat();

    @Accessor("depthFormat")
    GpuFormat truePortals$depthFormat();
}
