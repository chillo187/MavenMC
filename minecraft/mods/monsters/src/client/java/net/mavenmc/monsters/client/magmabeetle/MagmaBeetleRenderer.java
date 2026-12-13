package net.mavenmc.monsters.client.magmabeetle;

import net.mavenmc.monsters.TrueMonsters;
import net.mavenmc.monsters.magmabeetle.MagmaBeetle;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.LivingEntityEmissiveLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Renders the Magma Beetle: the base texture plus a glow layer for the lava cracks of its dome, the eyes, the belly
 * and the feet (vanilla emissive layer like the warden's, so shader packs treat it as light). The glow pulses.
 */
public class MagmaBeetleRenderer extends MobRenderer<MagmaBeetle, MagmaBeetleRenderState, MagmaBeetleModel> {
    private static final Identifier TEXTURE = TrueMonsters.id("textures/entity/magma_beetle/magma_beetle.png");
    private static final Identifier GLOW = TrueMonsters.id("textures/entity/magma_beetle/magma_beetle_glow.png");

    public MagmaBeetleRenderer(EntityRendererProvider.Context context) {
        super(context, new MagmaBeetleModel(context.bakeLayer(MagmaBeetleModel.LAYER)), 0.7F);
        addLayer(new LivingEntityEmissiveLayer<>(this, state -> GLOW, MagmaBeetleRenderer::glowAlpha,
                new MagmaBeetleModel(context.bakeLayer(MagmaBeetleModel.LAYER)),
                RenderTypes::entityTranslucentEmissive, false));
    }

    /** Pulse between 60 % and 100 %. */
    static float glowAlpha(MagmaBeetleRenderState state, float ageInTicks) {
        return 0.8F + 0.2F * Mth.sin(ageInTicks * 0.1F);
    }

    @Override
    public MagmaBeetleRenderState createRenderState() {
        return new MagmaBeetleRenderState();
    }

    @Override
    public void extractRenderState(MagmaBeetle beetle, MagmaBeetleRenderState state, float partialTicks) {
        super.extractRenderState(beetle, state, partialTicks);
        state.idleAnimationState.copyFrom(beetle.idleAnimationState);
        state.biteAnimationState.copyFrom(beetle.biteAnimationState);
    }

    @Override
    public Identifier getTextureLocation(MagmaBeetleRenderState state) {
        return TEXTURE;
    }
}
