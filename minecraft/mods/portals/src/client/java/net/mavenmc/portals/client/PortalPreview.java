package net.mavenmc.portals.client;

import net.mavenmc.portals.color.PortalColor;
import net.mavenmc.portals.color.PortalColors;
import net.mavenmc.portals.design.PortalDesigner;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.mavenmc.portals.style.PortalParticle;
import net.mavenmc.portals.style.PortalStyles;
import net.mavenmc.portals.style.PortalSurface;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Live preview of a portal in the designer (TP8d/TP8f): a flat front view (top view for lying portals) with the real
 * block textures – the frame block and the animated portal surface in its colour – as big as fits into the area.
 */
final class PortalPreview {
    private static final int BACKGROUND = 0xFF1B1B24;

    /** Which cells (u right, v up) are portal surface. */
    interface Mask {
        boolean portalAt(int u, int v);
    }

    private PortalPreview() {
    }

    static void draw(GuiGraphicsExtractor graphics, int x, int y, int w, int h, Mask mask, int width, int height, PortalColor color,
                     PortalSurface surface, PortalParticle particle, Block frameBlock) {
        draw(graphics, x, y, w, h, mask, width, height, color, surface, particle, frameBlock, Integer.MIN_VALUE, Integer.MIN_VALUE);
    }

    /** Like above; the cell (controlU, controlV) shows the Portal Control Block, blinking. */
    static void draw(GuiGraphicsExtractor graphics, int x, int y, int w, int h, Mask mask, int width, int height, PortalColor color,
                     PortalSurface surface, PortalParticle particle, Block frameBlock, int controlU, int controlV) {
        graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF373737);
        graphics.fill(x, y, x + w, y + h, BACKGROUND);
        int cols = width + 2;
        int rows = height + 2;
        int cell = Math.max(1, Math.min(16, Math.min((w - 8) / cols, (h - 8) / rows)));
        int gx = x + (w - cols * cell) / 2;
        int gy = y + (h - rows * cell) / 2;
        TextureAtlasSprite portal = sprite(Blocks.NETHER_PORTAL.defaultBlockState().setValue(PortalColors.COLOR, color)
                .setValue(PortalStyles.SURFACE, surface));
        TextureAtlasSprite frame = sprite(frameBlock.defaultBlockState());
        java.util.List<int[]> portalCells = new java.util.ArrayList<>();
        for (int gv = 0; gv < rows; gv++) {
            for (int gu = 0; gu < cols; gu++) {
                int u = gu - 1;
                int v = gv - 1;
                int sx = gx + gu * cell;
                int sy = gy + (rows - 1 - gv) * cell;
                if (mask.portalAt(u, v)) {
                    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, portal, sx, sy, cell, cell);
                    portalCells.add(new int[] {sx, sy});
                } else if (u == controlU && v == controlV) {
                    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(PortalDesigner.block().defaultBlockState()), sx, sy, cell, cell);
                    if ((System.currentTimeMillis() / 400) % 2 == 0) {
                        graphics.fill(sx, sy, sx + cell, sy + cell, 0x90FFFFFF);
                    }
                } else if (nextTo(mask, u, v)) {
                    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, frame, sx, sy, cell, cell);
                }
            }
        }
        // "Automatic" shows the particles of the chosen look.
        PreviewParticles.draw(graphics, portalCells, cell, particle == PortalParticle.AUTO ? surface.preset() : particle, color,
                x, y, x + w, y + h);
    }

    private static boolean nextTo(Mask mask, int u, int v) {
        for (int du = -1; du <= 1; du++) {
            for (int dv = -1; dv <= 1; dv++) {
                if ((du != 0 || dv != 0) && mask.portalAt(u + du, v + dv)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static TextureAtlasSprite sprite(BlockState state) {
        return Minecraft.getInstance().getModelManager().getBlockStateModelSet().getParticleMaterial(state).sprite();
    }
}
