package net.mavenmc.perspective.client.fade;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.mavenmc.perspective.client.FrameTimer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.gizmos.DrawableGizmoPrimitives;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaternionf;

/** Passes everything on; models and items get the opacity {@code alpha}. Names, bars and flames stay as they are. */
final class FadingCollector implements SubmitNodeCollector {
    private final OrderedSubmitNodeCollector target;
    private final float alpha;

    FadingCollector(OrderedSubmitNodeCollector target, float alpha) {
        this.target = target;
        this.alpha = alpha;
    }

    @Override
    public OrderedSubmitNodeCollector order(int order) {
        return target instanceof SubmitNodeCollector collector ? new FadingCollector(collector.order(order), alpha) : this;
    }

    @Override
    public <S> void submitModel(Model<? super S> model, S state, PoseStack poseStack, RenderType type, int light, int overlay,
                                int color, UvMapping uvMapping, int outlineColor) {
        long timer = FrameTimer.begin();
        RenderType faded = FadedMaterials.type(type);
        FrameTimer.end(timer);
        target.submitModel(model, state, poseStack, faded, light, overlay, FadedMaterials.fade(color, alpha),
                uvMapping, outlineColor);
    }

    @Override
    public void submitItem(PoseStack poseStack, ItemDisplayContext context, int light, int overlay, int outlineColor, int[] tints,
                           ItemQuads quads, ItemStackRenderState.FoilType foil) {
        long timer = FrameTimer.begin();
        int[] fadedTints = FadedMaterials.tints(tints, quads, alpha);
        ItemQuads fadedQuads = FadedMaterials.quads(quads);
        FrameTimer.end(timer);
        target.submitItem(poseStack, context, light, overlay, outlineColor, fadedTints, fadedQuads, foil);
    }

    @Override
    public void submitShadow(PoseStack poseStack, float radius, List<EntityRenderState.ShadowPiece> pieces) {
        target.submitShadow(poseStack, radius, pieces);
    }

    @Override
    public void submitNameTag(PoseStack poseStack, Vec3 position, int offset, Component name, boolean seeThrough, int light,
                              CameraRenderState camera) {
        target.submitNameTag(poseStack, position, offset, name, seeThrough, light, camera);
    }

    @Override
    public void submitText(PoseStack poseStack, float x, float y, FormattedCharSequence text, boolean shadow, Font.DisplayMode mode,
                           int light, int color, int background, int outline) {
        target.submitText(poseStack, x, y, text, shadow, mode, light, color, background, outline);
    }

    @Override
    public void submitTextBackground(PoseStack poseStack, float x0, float y0, float x1, float y1, int color, Font.DisplayMode mode,
                                     int light) {
        target.submitTextBackground(poseStack, x0, y0, x1, y1, color, mode, light);
    }

    @Override
    public void submitFlame(PoseStack poseStack, EntityRenderState state, Quaternionf rotation) {
        target.submitFlame(poseStack, state, rotation);
    }

    @Override
    public void submitLeash(PoseStack poseStack, EntityRenderState.LeashState leash) {
        target.submitLeash(poseStack, leash);
    }

    @Override
    public <S> void submitCrumblingOverlay(Model<? super S> model, S state, PoseStack poseStack, RenderType type, int light,
                                           int overlay, int color, ModelFeatureRenderer.CrumblingOverlay crumbling) {
        target.submitCrumblingOverlay(model, state, poseStack, type, light, overlay, color, crumbling);
    }

    @Override
    public void submitMovingBlock(PoseStack poseStack, MovingBlockRenderState block, int outlineColor) {
        target.submitMovingBlock(poseStack, block, outlineColor);
    }

    @Override
    public void submitBlockModel(PoseStack poseStack, RenderType type, List<BlockStateModelPart> parts, int[] tints, int light,
                                 int overlay, int outlineColor) {
        target.submitBlockModel(poseStack, type, parts, tints, light, overlay, outlineColor);
    }

    @Override
    public void submitBreakingBlockModel(PoseStack poseStack, List<BlockStateModelPart> parts, int progress, boolean cull) {
        target.submitBreakingBlockModel(poseStack, parts, progress, cull);
    }

    @Override
    public void submitShapeOutline(PoseStack poseStack, VoxelShape shape, RenderType type, int color, float width, boolean flag) {
        target.submitShapeOutline(poseStack, shape, type, color, width, flag);
    }

    @Override
    public void submitCustomGeometry(PoseStack poseStack, RenderType type, SubmitNodeCollector.CustomGeometryRenderer renderer) {
        target.submitCustomGeometry(poseStack, type, renderer);
    }

    @Override
    public void submitQuadParticleGroup(QuadParticleRenderState particles) {
        target.submitQuadParticleGroup(particles);
    }

    @Override
    public void submitGizmoPrimitives(DrawableGizmoPrimitives.Group group, CameraRenderState camera, boolean onTop) {
        target.submitGizmoPrimitives(group, camera, onTop);
    }
}
