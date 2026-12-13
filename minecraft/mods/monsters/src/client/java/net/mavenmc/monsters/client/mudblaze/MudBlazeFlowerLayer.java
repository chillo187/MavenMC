package net.mavenmc.monsters.client.mudblaze;

import com.mojang.blaze3d.vertex.PoseStack;
import net.mavenmc.monsters.mudblaze.MudBlaze;
import net.minecraft.client.model.monster.blaze.BlazeModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

/**
 * The flower on the Mud Blaze's head (owner 2026-12-13): the game's own poppy or dandelion block model, drawn like the
 * iron golem's flower and the mooshroom's mushrooms - attached to the head, so it turns with it. The poppy stands a
 * little left of the middle (like the flower in the owner's picture), the dandelion further right and a bit back.
 */
public class MudBlazeFlowerLayer extends RenderLayer<MudBlazeRenderState, BlazeModel> {
    /** The head's top is 4 px above its pivot. */
    private static final float HEAD_TOP = -4.0F / 16.0F;
    private static final float SCALE = 0.8F;

    public MudBlazeFlowerLayer(RenderLayerParent<MudBlazeRenderState, BlazeModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, MudBlazeRenderState state,
            float yRot, float xRot) {
        if (state.flowerBlock.isEmpty() || state.isInvisible) {
            return;
        }
        boolean dandelion = state.flower == MudBlaze.Flower.DANDELION;
        poseStack.pushPose();
        getParentModel().root().getChild("head").translateAndRotate(poseStack);
        // Position on the head in blocks (x: + is the blaze's left, the viewer's right when it faces you).
        poseStack.translate(dandelion ? 2.0F / 16.0F : -2.0F / 16.0F, HEAD_TOP - SCALE / 2.0F,
                dandelion ? 1.0F / 16.0F : -0.5F / 16.0F);
        poseStack.scale(-SCALE, -SCALE, SCALE);     // model space points down; block models point up
        poseStack.translate(-0.5F, -0.5F, -0.5F);
        state.flowerBlock.submit(poseStack, collector, light, LivingEntityRenderer.getOverlayCoords(state, 0.0F),
                state.outlineColor);
        poseStack.popPose();
    }
}
