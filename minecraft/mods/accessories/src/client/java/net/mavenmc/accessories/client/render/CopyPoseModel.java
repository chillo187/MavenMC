package net.mavenmc.accessories.client.render;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

/**
 * An accessory model that takes the pose of the player model it is worn on. After Artifacts'
 * {@code TransformCopyingHumanoidModel} (MIT). The source model is posed again in {@link #setupAnim} because models are
 * drawn later (submit nodes) and the player model is shared by all players.
 */
final class CopyPoseModel extends Model<HumanoidRenderState> {
    private final HumanoidModel<HumanoidRenderState> source;
    private final HumanoidModel<HumanoidRenderState> delegate;

    CopyPoseModel(HumanoidModel<HumanoidRenderState> source, HumanoidModel<HumanoidRenderState> delegate) {
        super(delegate.root(), delegate.renderType());
        this.source = source;
        this.delegate = delegate;
    }

    @Override
    public void setupAnim(HumanoidRenderState state) {
        delegate.setupAnim(state);
        source.setupAnim(state);
        copy(delegate.root(), source.root());
        copy(delegate.head, source.head);
        copy(delegate.hat, source.hat);
        copy(delegate.body, source.body);
        copy(delegate.leftArm, source.leftArm);
        copy(delegate.rightArm, source.rightArm);
        copy(delegate.leftLeg, source.leftLeg);
        copy(delegate.rightLeg, source.rightLeg);
    }

    private static void copy(ModelPart target, ModelPart from) {
        target.x = from.x;
        target.y = from.y;
        target.z = from.z;
        target.xRot = from.xRot;
        target.yRot = from.yRot;
        target.zRot = from.zRot;
        // multiplied: keeps the necklace's own part scale
        target.xScale *= from.xScale;
        target.yScale *= from.yScale;
        target.zScale *= from.zScale;
    }
}
