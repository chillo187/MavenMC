package net.mavenmc.weapons.client.dummy;

import com.mojang.blaze3d.vertex.PoseStack;
import net.mavenmc.weapons.TrueWeapons;
import net.mavenmc.weapons.dummy.TrainingDummy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Draws the training dummy (vanilla red hurt flash included) and its damage numbers and DPS. */
public class TrainingDummyRenderer extends LivingEntityRenderer<TrainingDummy, TrainingDummyRenderState, TrainingDummyModel> {
    private static final Identifier TEXTURE = TrueWeapons.id("textures/entity/training_dummy.png");
    private static final double NAME_DISTANCE = 8.0;
    private static final double AIMED_NAME_DISTANCE = 32.0;

    public TrainingDummyRenderer(EntityRendererProvider.Context context) {
        super(context, new TrainingDummyModel(context.bakeLayer(TrainingDummyModel.LAYER)), 0.5F);
    }

    @Override
    public Identifier getTextureLocation(TrainingDummyRenderState state) {
        return TEXTURE;
    }

    /**
     * The dummy's name (owner 2026-12-12): vanilla shows it for every non-mob living entity up to 64 blocks and through
     * walls. Here only up to 8 blocks, up to 32 blocks while the crosshair is on the dummy, and never through walls.
     */
    @Override
    protected boolean shouldShowName(TrainingDummy dummy, double distanceToCameraSq) {
        if (!super.shouldShowName(dummy, distanceToCameraSq)) {
            return false;
        }
        Entity camera = Minecraft.getInstance().getCameraEntity();
        if (camera == null || distanceToCameraSq > AIMED_NAME_DISTANCE * AIMED_NAME_DISTANCE) {
            return false;
        }
        Vec3 eye = camera.getEyePosition();
        boolean aimed = dummy.getBoundingBox().clip(eye,
                eye.add(camera.getViewVector(1.0F).scale(AIMED_NAME_DISTANCE))).isPresent();
        if (!aimed && distanceToCameraSq > NAME_DISTANCE * NAME_DISTANCE) {
            return false;
        }
        return visible(camera, eye, dummy.getEyePosition()) || visible(camera, eye, dummy.getBoundingBox().getCenter());
    }

    private static boolean visible(Entity camera, Vec3 from, Vec3 to) {
        return camera.level().clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, camera))
                .getType() == HitResult.Type.MISS;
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
