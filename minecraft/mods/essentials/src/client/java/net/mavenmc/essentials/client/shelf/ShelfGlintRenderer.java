package net.mavenmc.essentials.client.shelf;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Enchanted books in chiseled bookshelves shimmer (package B5): the slot of such a book is drawn again just in front of
 * the shelf with vanilla's "occupied" texture and then with the enchantment glint over it, as items get their glint.
 * Needs the contents from the server (True Essentials there); shelves without enchanted books draw nothing.
 */
public final class ShelfGlintRenderer implements BlockEntityRenderer<ChiseledBookShelfBlockEntity, ShelfGlintRenderer.State> {
    private static final Identifier BOOKS = Identifier.withDefaultNamespace("textures/block/chiseled_bookshelf_occupied.png");
    private static final RenderType BASE = RenderTypes.entityCutout(BOOKS);
    private static final RenderType GLINT = RenderTypes.itemCutoutGlint(BOOKS);
    /** In front of the block face, far enough that the copy never flickers against the block itself, even far away. */
    private static final float OUT = -0.01F;
    /** Inner edges of the slots in texture pixels (the frame of planks around them stays free). */
    private static final float[] COLUMNS = {1, 6, 11, 15};
    private static final float[][] ROWS = {{1, 7}, {9, 15}};
    private static final int SLOTS = 6;

    public static final class State extends BlockEntityRenderState {
        final boolean[] enchanted = new boolean[SLOTS];
        boolean any;
        int light;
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
        Direction facing = shelf.getBlockState().getValue(ChiseledBookShelfBlock.FACING);
        // The shelf is a full block: the light inside it is dark, the face is lit from the block in front.
        if (state.any && shelf.getLevel() != null) {
            state.light = LightCoordsUtil.getLightCoords(shelf.getLevel(), shelf.getBlockPos().relative(facing));
        }
        state.turn = switch (facing) {
            case EAST -> -90.0F;
            case SOUTH -> 180.0F;
            case WEST -> 90.0F;
            default -> 0.0F;
        };
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.any) {
            return;
        }
        poseStack.pushPose();
        poseStack.rotateAround(Axis.YP.rotationDegrees(state.turn), 0.5F, 0.0F, 0.5F);
        int light = state.light;
        SubmitNodeCollector.CustomGeometryRenderer quads = (pose, consumer) -> {
            for (int slot = 0; slot < SLOTS; slot++) {
                if (state.enchanted[slot]) {
                    slotQuad(pose, consumer, slot, light);
                }
            }
        };
        collector.submitCustomGeometry(poseStack, BASE, quads);
        collector.submitCustomGeometry(poseStack, GLINT, quads);
        poseStack.popPose();
    }

    /**
     * The inside of one slot on the north face (z = 0, seen from the north), as vanilla's slot models: columns from the
     * viewer's left (east, x near 1), rows from the top; the frame around the slots is left out.
     */
    private static void slotQuad(PoseStack.Pose pose, VertexConsumer consumer, int slot, int light) {
        int column = slot % 3;
        int row = slot / 3;
        float u0 = COLUMNS[column] / 16.0F;
        float u1 = COLUMNS[column + 1] / 16.0F;
        float v0 = ROWS[row][0] / 16.0F;
        float v1 = ROWS[row][1] / 16.0F;
        float x0 = 1.0F - u0;
        float x1 = 1.0F - u1;
        float y0 = 1.0F - v0;
        float y1 = 1.0F - v1;
        vertex(pose, consumer, x0, y0, u0, v0, light);
        vertex(pose, consumer, x0, y1, u0, v1, light);
        vertex(pose, consumer, x1, y1, u1, v1, light);
        vertex(pose, consumer, x1, y0, u1, v0, light);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer consumer, float x, float y, float u, float v, int light) {
        consumer.addVertex(pose, x, y, OUT).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(pose, 0.0F, 0.0F, -1.0F);
    }
}
