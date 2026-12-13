package net.mavenmc.monsters.client.ashguardian;

import net.mavenmc.monsters.TrueMonsters;
import net.mavenmc.monsters.ashguardian.AshGuardian;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.LivingEntityEmissiveLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Renders the Ash Guardian: the base texture plus a glow layer for lava veins, crystals, eyes and soles (vanilla
 * emissive layer like the warden's, so shader packs treat it as light). The glow pulses slowly and is at full
 * strength during the shockwave.
 */
public class AshGuardianRenderer extends MobRenderer<AshGuardian, AshGuardianRenderState, AshGuardianModel> {
    private static final Identifier TEXTURE = TrueMonsters.id("textures/entity/ash_guardian/ash_guardian.png");
    private static final Identifier GLOW = TrueMonsters.id("textures/entity/ash_guardian/ash_guardian_glow.png");

    public AshGuardianRenderer(EntityRendererProvider.Context context) {
        super(context, new AshGuardianModel(context.bakeLayer(AshGuardianModel.LAYER)), 1.0F);
        addLayer(new LivingEntityEmissiveLayer<>(this, state -> GLOW, AshGuardianRenderer::glowAlpha,
                new AshGuardianModel(context.bakeLayer(AshGuardianModel.LAYER)),
                RenderTypes::entityTranslucentEmissive, false));
    }

    /** Slow pulse between 55 % and 100 %; always 100 % during the shockwave. */
    static float glowAlpha(AshGuardianRenderState state, float ageInTicks) {
        if (state.shockwaving) {
            return 1.0F;
        }
        return 0.775F + 0.225F * Mth.sin(ageInTicks * 0.06F);
    }

    @Override
    public AshGuardianRenderState createRenderState() {
        return new AshGuardianRenderState();
    }

    @Override
    public void extractRenderState(AshGuardian guardian, AshGuardianRenderState state, float partialTicks) {
        super.extractRenderState(guardian, state, partialTicks);
        state.idleAnimationState.copyFrom(guardian.idleAnimationState);
        state.strikeAnimationState.copyFrom(guardian.strikeAnimationState);
        state.shockwaveAnimationState.copyFrom(guardian.shockwaveAnimationState);
        state.shockwaving = guardian.isShockwaving();
    }

    @Override
    public Identifier getTextureLocation(AshGuardianRenderState state) {
        return TEXTURE;
    }
}
