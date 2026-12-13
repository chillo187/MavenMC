package net.mavenmc.monsters.client.foreststag;

import com.mojang.blaze3d.vertex.PoseStack;
import net.mavenmc.monsters.TrueMonsters;
import net.mavenmc.monsters.foreststag.ForestStag;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** Renders the Forest Stag with its texture read from the owner's concept sheet; the female smaller (90 %). */
public class ForestStagRenderer extends MobRenderer<ForestStag, ForestStagRenderState, ForestStagModel> {
    private static final Identifier TEXTURE = TrueMonsters.id("textures/entity/forest_stag/forest_stag.png");

    public ForestStagRenderer(EntityRendererProvider.Context context) {
        super(context, new ForestStagModel(context.bakeLayer(ForestStagModel.LAYER)), 0.8F);
    }

    @Override
    public ForestStagRenderState createRenderState() {
        return new ForestStagRenderState();
    }

    @Override
    public void extractRenderState(ForestStag stag, ForestStagRenderState state, float partialTicks) {
        super.extractRenderState(stag, state, partialTicks);
        state.idleAnimationState.copyFrom(stag.idleAnimationState);
        state.grazeAnimationState.copyFrom(stag.grazeAnimationState);
        state.stompAnimationState.copyFrom(stag.stompAnimationState);
        state.ramAnimationState.copyFrom(stag.ramAnimationState);
        state.charging = stag.isCharging();
        state.female = stag.isFemale();
    }

    /** The female is drawn a little smaller. */
    @Override
    protected void scale(ForestStagRenderState state, PoseStack poseStack) {
        if (state.female) {
            poseStack.scale(ForestStag.FEMALE_SCALE, ForestStag.FEMALE_SCALE, ForestStag.FEMALE_SCALE);
        }
    }

    @Override
    public Identifier getTextureLocation(ForestStagRenderState state) {
        return TEXTURE;
    }
}
