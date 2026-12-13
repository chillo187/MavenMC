package net.mavenmc.monsters.client.mudblaze;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.monster.blaze.BlazeModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

/**
 * The vanilla poppy on the Mud Blaze's head (owner 2026-12-13): the game's own poppy block model, drawn like the
 * iron golem's flower and the mooshroom's mushrooms - attached to the head, so it turns with it. It stands on the
 * head a little left of the middle, like the flower in the owner's picture.
 */
public class MudBlazePoppyLayer extends RenderLayer<MudBlazeRenderState, BlazeModel> {
    /** Position on the head (blocks; the head's top is 4 px above its pivot) and size of the flower. */
    private static final float X = -2.0F / 16.0F;
    private static final float Z = -0.5F / 16.0F;
    private static final float HEAD_TOP = -4.0F / 16.0F;
    private static final float SCALE = 0.8F;

    public MudBlazePoppyLayer(RenderLayerParent<MudBlazeRenderState, BlazeModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, MudBlazeRenderState state,
            float yRot, float xRot) {
        if (state.poppy.isEmpty() || state.isInvisible) {
            return;
        }
        poseStack.pushPose();
        getParentModel().root().getChild("head").translateAndRotate(poseStack);
        poseStack.translate(X, HEAD_TOP - SCALE / 2.0F, Z);
        poseStack.scale(-SCALE, -SCALE, SCALE);     // model space points down; block models point up
        poseStack.translate(-0.5F, -0.5F, -0.5F);
        state.poppy.submit(poseStack, collector, light, LivingEntityRenderer.getOverlayCoords(state, 0.0F),
                state.outlineColor);
        poseStack.popPose();
    }
}
