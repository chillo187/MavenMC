package net.mavenmc.monsters.client.foreststag;

import net.mavenmc.monsters.TrueMonsters;
import net.mavenmc.monsters.foreststag.ForestStag;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** Renders the Forest Stag with its texture read from the owner's concept sheet. */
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
    }

    @Override
    public Identifier getTextureLocation(ForestStagRenderState state) {
        return TEXTURE;
    }
}
