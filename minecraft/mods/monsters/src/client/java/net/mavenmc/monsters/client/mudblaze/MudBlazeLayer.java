package net.mavenmc.monsters.client.mudblaze;

import net.mavenmc.monsters.TrueMonsters;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Model layer of the Mud Blaze: the original blaze mesh, exactly as the vanilla BlazeModel.createBodyLayer builds it
 * (head 8 x 8 x 8, twelve rods 2 x 8 x 2 in three rings, texture 64 x 32), plus the flower from the owner's picture -
 * two crossed flat planes on the head like a vanilla flower. The vanilla BlazeModel animates it (it only looks up its
 * parts by name), so the flower turns with the head. The flower planes come from tools/monsters/mud_blaze.py.
 */
public final class MudBlazeLayer {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(TrueMonsters.id("mud_blaze"), "main");

    private MudBlazeLayer() {
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().addBox(-4.0F, -4.0F, -4.0F,
                8.0F, 8.0F, 8.0F), PartPose.ZERO);
        // Rods: same cube and starting positions as vanilla (BlazeModel.setupAnim moves them every frame).
        CubeListBuilder rod = CubeListBuilder.create().texOffs(0, 16).addBox(0.0F, 0.0F, 0.0F, 2.0F, 8.0F, 2.0F);
        float f = 0.0F;
        for (int i = 0; i < 4; i++) {
            root.addOrReplaceChild("part" + i, rod, PartPose.offset(Mth.cos(f) * 9.0F, -2.0F + Mth.cos(i * 2 * 0.25F),
                    Mth.sin(f) * 9.0F));
            f += 1.5707964F;
        }
        f = 0.7853982F;
        for (int i = 4; i < 8; i++) {
            root.addOrReplaceChild("part" + i, rod, PartPose.offset(Mth.cos(f) * 7.0F, 2.0F + Mth.cos(i * 2 * 0.25F),
                    Mth.sin(f) * 7.0F));
            f += 1.5707964F;
        }
        f = 0.47123894F;
        for (int i = 8; i < 12; i++) {
            root.addOrReplaceChild("part" + i, rod, PartPose.offset(Mth.cos(f) * 5.0F, 11.0F + Mth.cos(i * 1.5F * 0.5F),
                    Mth.sin(f) * 5.0F));
            f += 1.5707964F;
        }
        // <generated-flower>
        head.addOrReplaceChild("flower_a", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-3.0F, -11.0F, 0.0F, 6, 11, 0),
                PartPose.offsetAndRotation(-2.0F, -4.0F, -0.5F, 0.0F, 0.7854F, 0.0F));
        head.addOrReplaceChild("flower_b", CubeListBuilder.create()
                .texOffs(44, 0).addBox(-3.0F, -11.0F, 0.0F, 6, 11, 0),
                PartPose.offsetAndRotation(-2.0F, -4.0F, -0.5F, 0.0F, -0.7854F, 0.0F));
        // </generated-flower>
        return LayerDefinition.create(mesh, 64, 32);
    }
}
