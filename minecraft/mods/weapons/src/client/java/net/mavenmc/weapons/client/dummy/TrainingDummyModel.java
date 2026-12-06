package net.mavenmc.weapons.client.dummy;

import net.mavenmc.weapons.TrueWeapons;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Own training dummy model (owner 2026-12-06): wooden base, post, crossbar arms, burlap body and head. Everything
 * above the base sways back and forth after a hit. Texture layout: see tools/weapons/dummy.py.
 */
public class TrainingDummyModel extends EntityModel<TrainingDummyRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(TrueWeapons.id("training_dummy"), "main");
    private final ModelPart dummy;

    public TrainingDummyModel(ModelPart root) {
        super(root);
        this.dummy = root.getChild("dummy");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("base", CubeListBuilder.create().texOffs(0, 0).addBox(-6.0F, 23.0F, -6.0F, 12.0F, 1.0F, 12.0F),
                PartPose.ZERO);
        // Pivot at the top of the base: the dummy sways around the foot of its post.
        PartDefinition dummy = root.addOrReplaceChild("dummy", CubeListBuilder.create(), PartPose.offset(0.0F, 23.0F, 0.0F));
        dummy.addOrReplaceChild("post", CubeListBuilder.create().texOffs(48, 0).addBox(-1.0F, -13.0F, -1.0F, 2.0F, 13.0F, 2.0F),
                PartPose.ZERO);
        dummy.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 16).addBox(-4.0F, -25.0F, -2.0F, 8.0F, 12.0F, 4.0F),
                PartPose.ZERO);
        dummy.addOrReplaceChild("head", CubeListBuilder.create().texOffs(24, 16).addBox(-4.0F, -33.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                PartPose.ZERO);
        dummy.addOrReplaceChild("bar", CubeListBuilder.create().texOffs(0, 32).addBox(-10.0F, -23.0F, -1.0F, 20.0F, 2.0F, 2.0F),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(TrainingDummyRenderState state) {
        super.setupAnim(state);
        if (state.wobble > 0.0F) {
            // Damped swing: up to ~11° right after the hit, fading out over half a second.
            dummy.xRot = -Mth.sin(state.wobble * 1.2F) * state.wobble * 0.02F;
        }
    }
}
