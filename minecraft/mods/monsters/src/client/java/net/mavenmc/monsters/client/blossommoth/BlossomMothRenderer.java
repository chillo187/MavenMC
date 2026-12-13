package net.mavenmc.monsters.client.blossommoth;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.mavenmc.monsters.TrueMonsters;
import net.mavenmc.monsters.blossommoth.BlossomMoth;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/**
 * Renders the Blossom Moth: fur read from the owner's concept sheet, wings painted in the sheet's palette; upright
 * while it rests on a trunk or wall.
 */
public class BlossomMothRenderer extends MobRenderer<BlossomMoth, BlossomMothRenderState, BlossomMothModel> {
    /** Upright on the wall the moth is lifted by this much (blocks; model space points down). */
    private static final float CLING_LIFT = -0.3F;
    /** ...and moved towards the wall it faces, so its legs touch the bark (model front is -z). */
    private static final float CLING_TO_WALL = -0.44F;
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
        state.restAnimationState.copyFrom(moth.restAnimationState);
        state.clinging = moth.isClinging();
    }

    /**
     * Sitting on a trunk or wall: drawn upright, head up and belly against the wall it faces (the entity turns to the
     * wall), lifted so its tail stays clear of the ground and moved against the wall.
     */
    @Override
    protected void scale(BlossomMothRenderState state, PoseStack poseStack) {
        if (state.clinging) {
            poseStack.translate(0.0F, CLING_LIFT, CLING_TO_WALL);
            poseStack.rotateAround(Axis.XP.rotationDegrees(-90.0F), 0.0F, 0.0F, 0.0F);
        }
    }

    @Override
    public Identifier getTextureLocation(BlossomMothRenderState state) {
        return TEXTURE;
    }
}
