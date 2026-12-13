package net.mavenmc.monsters.client.ghoststump;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

/**
 * The daisy on the Ghost Stump's moss cap, like the sheet's: the game's own oxeye daisy block model (drawn like the
 * iron golem's flower and the Mud Blaze's), at the front corner on the stump's right, moving with the trunk.
 */
public class GhostStumpFlowerLayer extends RenderLayer<GhostStumpRenderState, GhostStumpModel> {
    /** The cap's top is 15.5 px above the trunk's pivot. */
    private static final float CAP_TOP = -15.5F / 16.0F;
    private static final float SCALE = 0.5F;

    public GhostStumpFlowerLayer(RenderLayerParent<GhostStumpRenderState, GhostStumpModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, GhostStumpRenderState state,
            float yRot, float xRot) {
        if (state.flowerBlock.isEmpty() || state.isInvisible) {
            return;
        }
        poseStack.pushPose();
        getParentModel().root().getChild("body").translateAndRotate(poseStack);
        poseStack.translate(-6.0F / 16.0F, CAP_TOP - SCALE / 2.0F, -5.0F / 16.0F);
        poseStack.scale(-SCALE, -SCALE, SCALE);     // model space points down; block models point up
        poseStack.translate(-0.5F, -0.5F, -0.5F);
        state.flowerBlock.submit(poseStack, collector, light, LivingEntityRenderer.getOverlayCoords(state, 0.0F),
                state.outlineColor);
        poseStack.popPose();
    }
}
