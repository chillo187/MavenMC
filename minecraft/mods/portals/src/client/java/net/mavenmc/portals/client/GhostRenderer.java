package net.mavenmc.portals.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Draws see-through blueprint blocks (TP8g, owner feedback 2026-12-12): every ghost is a full-size cube with the
 * block's texture, tinted and half transparent, so the player sees which block goes where without it looking like a
 * real block. Drawn as custom geometry in the level's submit phase (Fabric {@code LevelRenderEvents.COLLECT_SUBMITS}).
 */
final class GhostRenderer {
    private static final RenderType TYPE = RenderTypes.entityTranslucent(TextureAtlas.LOCATION_BLOCKS);
    private static final int FULL_BRIGHT = 0xF000F0;
    /** Full block size (owner feedback 2026-12-12), a hair bigger so the faces do not flicker against real blocks. */
    private static final float INSET = -0.002F;
    /** Ghosts further away than this are not drawn. */
    private static final double RANGE = 96;

    /** One block to draw: where, which block, tint (RGB) and transparency. */
    record Ghost(BlockPos pos, BlockState state, int rgb, float alpha) {
    }

    private GhostRenderer() {
    }

    static void collect(LevelRenderContext context) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        List<Ghost> ghosts = new ArrayList<>(BlueprintGhosts.ghosts());
        ghosts.addAll(BlueprintPlacement.preview(minecraft));
        if (ghosts.isEmpty()) {
            return;
        }
        Vec3 camera = minecraft.gameRenderer.mainCamera().position();
        PoseStack poseStack = context.poseStack();
        poseStack.pushPose();
        poseStack.translate(-camera.x, -camera.y, -camera.z);
        List<Ghost> visible = new ArrayList<>();
        for (Ghost ghost : ghosts) {
            if (Vec3.atCenterOf(ghost.pos()).distanceToSqr(camera) <= RANGE * RANGE) {
                visible.add(ghost);
            }
        }
        context.submitNodeCollector().submitCustomGeometry(poseStack, TYPE, (pose, consumer) -> {
            for (Ghost ghost : visible) {
                TextureAtlasSprite sprite = minecraft.getModelManager().getBlockStateModelSet().getParticleMaterial(ghost.state()).sprite();
                cube(consumer, pose, ghost, sprite);
            }
        });
        poseStack.popPose();
    }

    private static void cube(VertexConsumer c, PoseStack.Pose pose, Ghost g, TextureAtlasSprite s) {
        float x0 = g.pos().getX() + INSET;
        float y0 = g.pos().getY() + INSET;
        float z0 = g.pos().getZ() + INSET;
        float x1 = g.pos().getX() + 1 - INSET;
        float y1 = g.pos().getY() + 1 - INSET;
        float z1 = g.pos().getZ() + 1 - INSET;
        int r = (g.rgb() >> 16) & 0xFF;
        int gr = (g.rgb() >> 8) & 0xFF;
        int b = g.rgb() & 0xFF;
        int a = Math.round(g.alpha() * 255);
        float u0 = s.getU0();
        float u1 = s.getU1();
        float v0 = s.getV0();
        float v1 = s.getV1();
        // down, up, north, south, west, east (counter-clockwise seen from outside)
        quad(c, pose, r, gr, b, a, u0, u1, v0, v1, 0, -1, 0, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1);
        quad(c, pose, r, gr, b, a, u0, u1, v0, v1, 0, 1, 0, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        quad(c, pose, r, gr, b, a, u0, u1, v0, v1, 0, 0, -1, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0);
        quad(c, pose, r, gr, b, a, u0, u1, v0, v1, 0, 0, 1, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1);
        quad(c, pose, r, gr, b, a, u0, u1, v0, v1, -1, 0, 0, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1);
        quad(c, pose, r, gr, b, a, u0, u1, v0, v1, 1, 0, 0, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0);
    }

    private static void quad(VertexConsumer c, PoseStack.Pose pose, int r, int g, int b, int a, float u0, float u1, float v0, float v1,
                             float nx, float ny, float nz, float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz) {
        vertex(c, pose, ax, ay, az, r, g, b, a, u0, v0, nx, ny, nz);
        vertex(c, pose, bx, by, bz, r, g, b, a, u0, v1, nx, ny, nz);
        vertex(c, pose, cx, cy, cz, r, g, b, a, u1, v1, nx, ny, nz);
        vertex(c, pose, dx, dy, dz, r, g, b, a, u1, v0, nx, ny, nz);
    }

    private static void vertex(VertexConsumer c, PoseStack.Pose pose, float x, float y, float z, int r, int g, int b, int a, float u,
                               float v, float nx, float ny, float nz) {
        c.addVertex(pose, x, y, z).setColor(r, g, b, a).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT)
                .setNormal(pose, nx, ny, nz);
    }
}
