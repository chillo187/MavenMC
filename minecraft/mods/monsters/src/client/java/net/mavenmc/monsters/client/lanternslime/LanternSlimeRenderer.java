package net.mavenmc.monsters.client.lanternslime;

import net.mavenmc.monsters.TrueMonsters;
import net.mavenmc.monsters.lanternslime.LanternSlime;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.LivingEntityEmissiveLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Renders the Lantern Slime in three passes, like the vanilla slime's inner body and translucent outer layer:
 * <ol>
 * <li>the inner parts (seeds, leaves, stem, lobes) with the base texture;</li>
 * <li>a glow layer for the seeds and lobes (vanilla emissive layer, so shader packs treat it as light);</li>
 * <li>the half see-through shell, glowing and translucent (vanilla translucent emissive render type).</li>
 * </ol>
 * The glow breathes slowly.
 */
public class LanternSlimeRenderer extends MobRenderer<LanternSlime, LanternSlimeRenderState, LanternSlimeModel> {
    private static final Identifier TEXTURE = TrueMonsters.id("textures/entity/lantern_slime/lantern_slime.png");
    private static final Identifier GLOW = TrueMonsters.id("textures/entity/lantern_slime/lantern_slime_glow.png");

    public LanternSlimeRenderer(EntityRendererProvider.Context context) {
        super(context, new LanternSlimeModel(context.bakeLayer(LanternSlimeModel.LAYER), false), 0.3F);
        addLayer(new LivingEntityEmissiveLayer<>(this, state -> GLOW, LanternSlimeRenderer::glowAlpha,
                new LanternSlimeModel(context.bakeLayer(LanternSlimeModel.LAYER), false),
                RenderTypes::entityTranslucentEmissive, false));
        addLayer(new LivingEntityEmissiveLayer<>(this, state -> TEXTURE, LanternSlimeRenderer::shellAlpha,
                new LanternSlimeModel(context.bakeLayer(LanternSlimeModel.LAYER), true),
                RenderTypes::entityTranslucentEmissive, false));
    }

    /** Slow breathing between 70 % and 100 %. */
    static float glowAlpha(LanternSlimeRenderState state, float ageInTicks) {
        return 0.85F + 0.15F * Mth.sin(ageInTicks * 0.05F);
    }

    /** The shell breathes a little less, so it stays half see-through. */
    static float shellAlpha(LanternSlimeRenderState state, float ageInTicks) {
        return 0.92F + 0.08F * Mth.sin(ageInTicks * 0.05F);
    }

    @Override
    public LanternSlimeRenderState createRenderState() {
        return new LanternSlimeRenderState();
    }

    @Override
    public void extractRenderState(LanternSlime slime, LanternSlimeRenderState state, float partialTicks) {
        super.extractRenderState(slime, state, partialTicks);
        state.hoverAnimationState.copyFrom(slime.hoverAnimationState);
        state.bumpAnimationState.copyFrom(slime.bumpAnimationState);
    }

    @Override
    public Identifier getTextureLocation(LanternSlimeRenderState state) {
        return TEXTURE;
    }
}
