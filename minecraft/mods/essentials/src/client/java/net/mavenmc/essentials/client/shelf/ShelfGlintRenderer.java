package net.mavenmc.essentials.client.shelf;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.mavenmc.essentials.TrueEssentials;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Enchanted books in chiseled bookshelves shimmer (package B5, port of Handy Bookshelf's renderer, MIT): one quad per slot
 * with an enchanted book, drawn with the item glint render type ({@code itemCutoutGlintSpecial}). The base texture is a
 * mask with only the books (the dark back of the shelf is cut away), and the glint is composited over it in the same pass,
 * as items get their glint – no second copy of the slot, so nothing flickers, with or without shaders. The glint
 * coordinates come from UV3 in block space at the old entity glint density. Needs the contents from the server.
 */
public final class ShelfGlintRenderer implements BlockEntityRenderer<ChiseledBookShelfBlockEntity, ShelfGlintRenderer.State> {
    private static final Identifier MASK = TrueEssentials.id("textures/block/chiseled_bookshelf_glint_mask.png");
    private static final RenderType GLINT = RenderTypes.itemCutoutGlintSpecial(MASK);
    /** Slightly in front of the north face (z = 0). */
    private static final float GLINT_Z = -0.001F;
    /** The item glint pipeline scales glint coordinates by 8; 0.16 / 8 keeps the entity glint density. */
    private static final float GLINT_UV_SCALE = 0.16F / 8.0F;
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final int SLOTS = 6;
    /** Per slot (0–2 top row left to right, 3–5 bottom): quad x0, y0, x1, y1 and mask u0, v0, u1, v1, in 16ths. */
    private static final float[][] GEOMETRY = {
        {10, 8, 16, 16, 0, 0, 6, 8},
        {5, 8, 10, 16, 6, 0, 11, 8},
        {0, 8, 5, 16, 11, 0, 16, 8},
        {10, 0, 16, 8, 0, 8, 6, 16},
        {5, 0, 10, 8, 6, 8, 11, 16},
        {0, 0, 5, 8, 11, 8, 16, 16},
    };

    public static final class State extends BlockEntityRenderState {
        final boolean[] enchanted = new boolean[SLOTS];
        boolean any;
        float turn;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ChiseledBookShelfBlockEntity shelf, State state, float partialTick, Vec3 cameraPos,
                                   ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(shelf, state, partialTick, cameraPos, crumbling);
        state.any = false;
        boolean on = TrueEssentialsClient.CONFIG.get().build().shelfGlint();
        for (int slot = 0; slot < SLOTS; slot++) {
            state.enchanted[slot] = on && shelf.getItem(slot).is(Items.ENCHANTED_BOOK);
            state.any |= state.enchanted[slot];
        }
        state.turn = switch (shelf.getBlockState().getValue(ChiseledBookShelfBlock.FACING)) {
            case EAST -> -90.0F;
            case SOUTH -> -180.0F;
            case WEST -> -270.0F;
            default -> 0.0F;
        };
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.any) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.0F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(state.turn));
        poseStack.translate(-0.5F, 0.0F, -0.5F);
        collector.submitCustomGeometry(poseStack, GLINT, (pose, consumer) -> {
            for (int slot = 0; slot < SLOTS; slot++) {
                if (state.enchanted[slot]) {
                    glintQuad(pose, consumer, GEOMETRY[slot]);
                }
            }
        });
        poseStack.popPose();
    }

    /**
     * Counter-clockwise as seen from in front of the north face (the glint pipeline culls back faces). U is flipped: the
     * north face maps U left to right as X decreases. UV3 carries the glint coordinates in block space (V flipped).
     */
    private static void glintQuad(PoseStack.Pose pose, VertexConsumer consumer, float[] g) {
        float x0 = g[0] / 16.0F;
        float y0 = g[1] / 16.0F;
        float x1 = g[2] / 16.0F;
        float y1 = g[3] / 16.0F;
        float u0 = g[4] / 16.0F;
        float v0 = g[5] / 16.0F;
        float u1 = g[6] / 16.0F;
        float v1 = g[7] / 16.0F;
        vertex(pose, consumer, x0, y1, u1, v0, x0, y0);
        vertex(pose, consumer, x1, y1, u0, v0, x1, y0);
        vertex(pose, consumer, x1, y0, u0, v1, x1, y1);
        vertex(pose, consumer, x0, y0, u1, v1, x0, y1);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer consumer, float x, float y, float u, float v, float glintU, float glintV) {
        consumer.addVertex(pose, x, y, GLINT_Z).setColor(255, 255, 255, 255).setUv(u, v)
                .setUv3(glintU * GLINT_UV_SCALE, glintV * GLINT_UV_SCALE).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(FULL_BRIGHT).setNormal(pose, 0.0F, 0.0F, -1.0F);
    }
}
