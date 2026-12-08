package net.mavenmc.accessories.client.render;

import java.util.function.Function;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

/**
 * A belt with one charm hanging at the front, slightly to the side (Artifacts {@code BeltModel} and {@code CharmPose},
 * MIT; we have one belt slot, so always Artifacts' first charm position).
 */
final class WornBeltModel extends HumanoidModel<HumanoidRenderState> {
    private final ModelPart charm;
    private final float xOffset;
    private final float zOffset;
    private final float rotation;

    WornBeltModel(ModelPart root, Function<Identifier, RenderType> renderType, float xOffset, float zOffset, float rotation) {
        super(root, renderType);
        this.charm = body.getChild("charm");
        this.xOffset = xOffset;
        this.zOffset = zOffset;
        this.rotation = rotation;
    }

    @Override
    public void setupAnim(HumanoidRenderState state) {
        super.setupAnim(state);
        charm.setPos(xOffset, 9, zOffset);
        charm.yRot = rotation;
    }
}
