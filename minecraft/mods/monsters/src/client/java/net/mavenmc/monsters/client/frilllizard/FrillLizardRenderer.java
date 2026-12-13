package net.mavenmc.monsters.client.frilllizard;

import com.mojang.blaze3d.vertex.PoseStack;
import net.mavenmc.monsters.TrueMonsters;
import net.mavenmc.monsters.frilllizard.FrillLizard;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/**
 * Renders the Frill Lizard in the sheet's colours; saddle and harness only while it wears a saddle. Drawn 15 % larger
 * than its model (owner 2026-12-13: about 20 % bigger, above all longer - the model itself also grew longer).
 */
public class FrillLizardRenderer extends MobRenderer<FrillLizard, FrillLizardRenderState, FrillLizardModel> {
    private static final Identifier TEXTURE = TrueMonsters.id("textures/entity/frill_lizard/frill_lizard.png");

    public FrillLizardRenderer(EntityRendererProvider.Context context) {
        super(context, new FrillLizardModel(context.bakeLayer(FrillLizardModel.LAYER)), 1.0F);
    }

    @Override
    public FrillLizardRenderState createRenderState() {
        return new FrillLizardRenderState();
    }

    @Override
    public void extractRenderState(FrillLizard lizard, FrillLizardRenderState state, float partialTicks) {
        super.extractRenderState(lizard, state, partialTicks);
        state.idleAnimationState.copyFrom(lizard.idleAnimationState);
        state.spitAnimationState.copyFrom(lizard.spitAnimationState);
        state.run = FrillLizard.runAmount(lizard.walkAnimation.speed(partialTicks));
        state.saddled = lizard.hasSaddle();
    }

    @Override
    protected void scale(FrillLizardRenderState state, PoseStack poseStack) {
        poseStack.scale(FrillLizard.RENDER_SCALE, FrillLizard.RENDER_SCALE, FrillLizard.RENDER_SCALE);
    }

    @Override
    public Identifier getTextureLocation(FrillLizardRenderState state) {
        return TEXTURE;
    }
}
