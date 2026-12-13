package net.mavenmc.monsters.client.nagaqueen;

import com.mojang.blaze3d.vertex.PoseStack;
import net.mavenmc.monsters.TrueMonsters;
import net.mavenmc.monsters.nagaqueen.NagaSegment;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** Renders a Naga Queen body segment twice the model's size, smaller towards her tail. */
public class NagaSegmentRenderer extends MobRenderer<NagaSegment, NagaSegmentRenderState, NagaSegmentModel> {
    private static final Identifier TEXTURE = TrueMonsters.id("textures/entity/naga_segment/naga_segment.png");

    public NagaSegmentRenderer(EntityRendererProvider.Context context) {
        super(context, new NagaSegmentModel(context.bakeLayer(NagaSegmentModel.LAYER)), 0.6F);
    }

    @Override
    public NagaSegmentRenderState createRenderState() {
        return new NagaSegmentRenderState();
    }

    @Override
    public void extractRenderState(NagaSegment segment, NagaSegmentRenderState state, float partialTicks) {
        super.extractRenderState(segment, state, partialTicks);
        state.segmentScale = segment.segmentScale();
    }

    @Override
    protected void scale(NagaSegmentRenderState state, PoseStack poseStack) {
        float scale = NagaQueenRenderer.SCALE * state.segmentScale;
        poseStack.scale(scale, scale, scale);
    }

    @Override
    public Identifier getTextureLocation(NagaSegmentRenderState state) {
        return TEXTURE;
    }
}
