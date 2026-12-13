package net.mavenmc.monsters.client.flameghost;

import net.mavenmc.monsters.TrueMonsters;
import net.mavenmc.monsters.flameghost.FlameGhost;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.LivingEntityEmissiveLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Renders the Flame Ghost: the base texture plus a glow layer for everything that burns - eyes, horns, the lava in
 * its chest, the arms and the flame it floats on (vanilla emissive layer like the warden's, so shader packs treat it
 * as light). The glow flickers a little (concept: "leichtes Flackern"). The model itself hovers above the ground.
 */
public class FlameGhostRenderer extends MobRenderer<FlameGhost, FlameGhostRenderState, FlameGhostModel> {
    private static final Identifier TEXTURE = TrueMonsters.id("textures/entity/flame_ghost/flame_ghost.png");
    private static final Identifier GLOW = TrueMonsters.id("textures/entity/flame_ghost/flame_ghost_glow.png");

    public FlameGhostRenderer(EntityRendererProvider.Context context) {
        super(context, new FlameGhostModel(context.bakeLayer(FlameGhostModel.LAYER)), 0.4F);
        addLayer(new LivingEntityEmissiveLayer<>(this, state -> GLOW, FlameGhostRenderer::glowAlpha,
                new FlameGhostModel(context.bakeLayer(FlameGhostModel.LAYER)),
                RenderTypes::entityTranslucentEmissive, false));
    }

    /** Flicker between 70 % and 100 %: two sine waves that do not line up, like a flame. */
    static float glowAlpha(FlameGhostRenderState state, float ageInTicks) {
        return 0.85F + 0.15F * Mth.sin(ageInTicks * 0.9F) * Mth.sin(ageInTicks * 0.37F);
    }

    @Override
    public FlameGhostRenderState createRenderState() {
        return new FlameGhostRenderState();
    }

    @Override
    public void extractRenderState(FlameGhost ghost, FlameGhostRenderState state, float partialTicks) {
        super.extractRenderState(ghost, state, partialTicks);
        state.hoverAnimationState.copyFrom(ghost.hoverAnimationState);
        state.shootAnimationState.copyFrom(ghost.shootAnimationState);
    }

    @Override
    public Identifier getTextureLocation(FlameGhostRenderState state) {
        return TEXTURE;
    }
}
