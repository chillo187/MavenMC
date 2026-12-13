package net.mavenmc.monsters.client.ghoststump;

import net.mavenmc.monsters.TrueMonsters;
import net.mavenmc.monsters.ghoststump.GhostStump;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.LivingEntityEmissiveLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/**
 * Renders the Ghost Stump: texture read from the owner's concept sheet, a glow layer for its eyes while it is awake;
 * while it sits and rests by day its eyes are closed (a second texture, no glow). Only grass grows on its head (owner 2026-12-13: no flower).
 */
public class GhostStumpRenderer extends MobRenderer<GhostStump, GhostStumpRenderState, GhostStumpModel> {
    private static final Identifier TEXTURE = TrueMonsters.id("textures/entity/ghost_stump/ghost_stump.png");
    private static final Identifier GLOW = TrueMonsters.id("textures/entity/ghost_stump/ghost_stump_glow.png");
    /** Resting by day it closes its eyes (owner 2026-12-13). */
    private static final Identifier SLEEPING = TrueMonsters.id("textures/entity/ghost_stump/ghost_stump_sleeping.png");

    public GhostStumpRenderer(EntityRendererProvider.Context context) {
        super(context, new GhostStumpModel(context.bakeLayer(GhostStumpModel.LAYER)), 0.6F);
        addLayer(new LivingEntityEmissiveLayer<>(this, state -> GLOW,
                (state, ageInTicks) -> eyesClosed(state) ? 0.0F : 1.0F, new GhostStumpModel(context.bakeLayer(GhostStumpModel.LAYER)), RenderTypes::entityTranslucentEmissive,
                false));
    }

    @Override
    public GhostStumpRenderState createRenderState() {
        return new GhostStumpRenderState();
    }

    @Override
    public void extractRenderState(GhostStump stump, GhostStumpRenderState state, float partialTicks) {
        super.extractRenderState(stump, state, partialTicks);
        state.idleAnimationState.copyFrom(stump.idleAnimationState);
        state.swingAnimationState.copyFrom(stump.swingAnimationState);
        state.rootsAnimationState.copyFrom(stump.rootsAnimationState);
        state.awake = stump.isAwake();
        state.sit = stump.sitAmount(partialTicks);
    }

    /** Its eyes are closed while it sits and rests. */
    static boolean eyesClosed(GhostStumpRenderState state) {
        return !state.awake && state.sit > 0.5F;
    }

    @Override
    public Identifier getTextureLocation(GhostStumpRenderState state) {
        return eyesClosed(state) ? SLEEPING : TEXTURE;
    }
}
