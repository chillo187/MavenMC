package net.mavenmc.monsters.client.blossommoth;

import net.mavenmc.monsters.TrueMonsters;
import net.mavenmc.monsters.blossommoth.BlossomMoth;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** Renders the Blossom Moth: fur read from the owner's concept sheet, wings painted in the sheet's palette. */
public class BlossomMothRenderer extends MobRenderer<BlossomMoth, BlossomMothRenderState, BlossomMothModel> {
    private static final Identifier TEXTURE = TrueMonsters.id("textures/entity/blossom_moth/blossom_moth.png");

    public BlossomMothRenderer(EntityRendererProvider.Context context) {
        super(context, new BlossomMothModel(context.bakeLayer(BlossomMothModel.LAYER)), 0.35F);
    }

    @Override
    public BlossomMothRenderState createRenderState() {
        return new BlossomMothRenderState();
    }

    @Override
    public void extractRenderState(BlossomMoth moth, BlossomMothRenderState state, float partialTicks) {
        super.extractRenderState(moth, state, partialTicks);
        state.flutterAnimationState.copyFrom(moth.flutterAnimationState);
        state.diveAnimationState.copyFrom(moth.diveAnimationState);
        state.pollenAnimationState.copyFrom(moth.pollenAnimationState);
    }

    @Override
    public Identifier getTextureLocation(BlossomMothRenderState state) {
        return TEXTURE;
    }
}
