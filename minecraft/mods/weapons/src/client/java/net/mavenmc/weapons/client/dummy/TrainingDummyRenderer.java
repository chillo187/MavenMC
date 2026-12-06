package net.mavenmc.weapons.client.dummy;

import com.mojang.blaze3d.vertex.PoseStack;
import net.mavenmc.weapons.TrueWeapons;
import net.mavenmc.weapons.dummy.TrainingDummy;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

/** Draws the training dummy (vanilla red hurt flash included) and its damage numbers and DPS. */
public class TrainingDummyRenderer extends LivingEntityRenderer<TrainingDummy, TrainingDummyRenderState, TrainingDummyModel> {
    private static final Identifier TEXTURE = TrueWeapons.id("textures/entity/training_dummy.png");

    public TrainingDummyRenderer(EntityRendererProvider.Context context) {
        super(context, new TrainingDummyModel(context.bakeLayer(TrainingDummyModel.LAYER)), 0.5F);
    }

    @Override
    public Identifier getTextureLocation(TrainingDummyRenderState state) {
        return TEXTURE;
    }

    @Override
    public TrainingDummyRenderState createRenderState() {
        return new TrainingDummyRenderState();
    }

    @Override
    public void extractRenderState(TrainingDummy dummy, TrainingDummyRenderState state, float partialTick) {
        super.extractRenderState(dummy, state, partialTick);
        state.entityId = dummy.getId();
        state.wobble = dummy.hurtTime > 0 ? dummy.hurtTime - partialTick : 0.0F;
    }

    @Override
    public void submit(TrainingDummyRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                       CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        DummyDamageNumbers.submit(state, poseStack, collector, camera);
    }
}
