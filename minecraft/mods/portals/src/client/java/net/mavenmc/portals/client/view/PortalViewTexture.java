package net.mavenmc.portals.client.view;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.textures.GpuSampler;
import net.minecraft.client.renderer.texture.AbstractTexture;

/** The picture behind a portal as a texture the level renderer can draw with (it belongs to the render target). */
final class PortalViewTexture extends AbstractTexture {
    void bind(RenderTarget target, GpuSampler sampler) {
        this.texture = target.getColorTexture();
        this.textureView = target.getColorTextureView();
        this.sampler = sampler;
    }

    @Override
    public void close() {
        // The render target owns the GPU texture.
    }
}
