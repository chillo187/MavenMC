package net.mavenmc.monsters.client.nagaqueen;

import com.mojang.blaze3d.vertex.PoseStack;
import net.mavenmc.monsters.TrueMonsters;
import net.mavenmc.monsters.nagaqueen.NagaQueen;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.LivingEntityEmissiveLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

/** Renders the Naga Queen's head and fore-body twice the model's size, with glowing eyes. */
public class NagaQueenRenderer extends MobRenderer<NagaQueen, NagaQueenRenderState, NagaQueenModel> {
    private static final Identifier TEXTURE = TrueMonsters.id("textures/entity/naga_queen/naga_queen.png");
    private static final Identifier GLOW = TrueMonsters.id("textures/entity/naga_queen/naga_queen_glow.png");
    public static final float SCALE = 2.0F;

    public NagaQueenRenderer(EntityRendererProvider.Context context) {
        super(context, new NagaQueenModel(context.bakeLayer(NagaQueenModel.LAYER)), 1.3F);
        addLayer(new LivingEntityEmissiveLayer<>(this, state -> GLOW, (state, ageInTicks) -> 1.0F,
                new NagaQueenModel(context.bakeLayer(NagaQueenModel.LAYER)), RenderTypes::entityTranslucentEmissive,
                false));
    }

    @Override
    public NagaQueenRenderState createRenderState() {
        return new NagaQueenRenderState();
    }

    @Override
    public void extractRenderState(NagaQueen naga, NagaQueenRenderState state, float partialTicks) {
        super.extractRenderState(naga, state, partialTicks);
        state.idleAnimationState.copyFrom(naga.idleAnimationState);
        state.hissAnimationState.copyFrom(naga.hissAnimationState);
        state.biteAnimationState.copyFrom(naga.biteAnimationState);
    }

    @Override
    protected void scale(NagaQueenRenderState state, PoseStack poseStack) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }

    @Override
    protected AABB getBoundingBoxForCulling(NagaQueen naga, float partialTicks) {
        return naga.getBoundingBox().inflate(1.0, 0.5, 1.0);
    }

    @Override
    public Identifier getTextureLocation(NagaQueenRenderState state) {
        return TEXTURE;
    }
}
