package net.mavenmc.accessories.client.render;

import java.util.Set;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;

/**
 * Geometry of the accessories worn on the player. Taken from Artifacts by Wouter Pauwels / ochotonida (MIT,
 * {@code artifacts.client.item.mesh.*}, 26.1 branch; owner decision 2026-12-07 "take the Artifacts models"), reduced to
 * the pieces True Accessories uses. The vampire fangs and the lucky charm clover (S5) are ours, too. The crown is ours: the head box of a vanilla helmet, for the Mythic Metals
 * Decorations crown textures (MIT).
 */
final class AccessoryMeshes {
    private AccessoryMeshes() {
    }

    // ---- head (Artifacts HeadMeshDefinitions) ----

    private static MeshDefinition emptyHat(CubeListBuilder head) {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        mesh.getRoot().addOrReplaceChild("head", head, PartPose.ZERO);
        mesh.getRoot().retainExactParts(Set.of("head"));
        return mesh;
    }

    private static MeshDefinition hat(CubeListBuilder head) {
        head.texOffs(0, 0);
        head.addBox(-4, -8, -4, 8, 8, 8, new CubeDeformation(0.51F));
        return emptyHat(head);
    }

    private static MeshDefinition diagonalHat(CubeListBuilder head, CubeListBuilder diagonal, String name) {
        MeshDefinition mesh = hat(head);
        mesh.getRoot().getChild("head").addOrReplaceChild(name, diagonal,
                PartPose.rotation(45 * (float) Math.PI / 180, 0, 0));
        return mesh;
    }

    static MeshDefinition nightVisionGoggles() {
        CubeListBuilder head = CubeListBuilder.create();
        head.texOffs(0, 21);
        head.addBox(-4, -6, -5 + 0.05F, 8, 4, 1);
        head.texOffs(0, 16);
        head.addBox(1.5F, -5, -8 + 0.05F, 2, 2, 3);
        head.texOffs(10, 16);
        head.addBox(-3.5F, -5, -8 + 0.05F, 2, 2, 3);
        return hat(head);
    }

    static MeshDefinition snorkel() {
        CubeListBuilder head = CubeListBuilder.create();
        CubeListBuilder tube = CubeListBuilder.create();
        head.texOffs(32, 0);
        head.addBox(-2, -1.5F, -6, 8, 2, 2);
        tube.texOffs(0, 16);
        tube.addBox(4.01F, -5, -3, 2, 2, 12);
        return diagonalHat(head, tube, "tube");
    }

    private static MeshDefinition brimmedHat(CubeListBuilder head) {
        head.texOffs(0, 16);
        head.addBox(-8, -5.125F, -8, 16, 0, 16);
        return hat(head);
    }

    static MeshDefinition anglersHat() {
        CubeListBuilder head = CubeListBuilder.create();
        head.texOffs(24, -4);
        head.addBox(4 + 0.51F, -13.125F - 0.51F, 0.2505F, 0, 8, 4, new CubeDeformation(0, 0.51F, 0.2505F));
        return brimmedHat(head);
    }

    static MeshDefinition drinkingHat() {
        CubeListBuilder head = CubeListBuilder.create();
        CubeListBuilder straws = CubeListBuilder.create();
        head.texOffs(32, 11);
        head.addBox(-4, -6, -8, 8, 1, 4);           // hat shade
        head.texOffs(32, 0);
        head.addBox(4, -11, -1, 3, 6, 3);           // cans
        head.texOffs(44, 0);
        head.addBox(-7, -11, -1, 3, 6, 3);
        head.texOffs(32, 9);
        head.addBox(-6, -1, -5, 12, 1, 1);          // middle straw
        straws.texOffs(0, 16);
        straws.addBox(5, -4, -3, 1, 1, 8);          // side straws
        straws.texOffs(18, 16);
        straws.addBox(-6, -4, -3, 1, 1, 8);
        return diagonalHat(head, straws, "straws");
    }

    static MeshDefinition cowboyHat() {
        CubeListBuilder head = CubeListBuilder.create();
        CubeListBuilder leftBrim = CubeListBuilder.create();
        CubeListBuilder rightBrim = CubeListBuilder.create();
        head.texOffs(-16, 16);
        head.addBox(-6, -5.125F, -8, 12, 0, 16);
        leftBrim.texOffs(24 - 16, 16);
        leftBrim.addBox(0, 0, 0, 2, 0, 16);
        rightBrim.texOffs(28 - 16, 16);
        rightBrim.addBox(0, 0, 0, 2, 0, 16);
        MeshDefinition mesh = hat(head);
        mesh.getRoot().getChild("head").addOrReplaceChild("left_brim", leftBrim,
                PartPose.offsetAndRotation(6, -5.125F, -8, 0, 0, -45 * (float) Math.PI / 180));
        mesh.getRoot().getChild("head").addOrReplaceChild("right_brim", rightBrim,
                PartPose.offsetAndRotation(-6 - 1.41421F, -5.125F - 1.41421F, -8, 0, 0, 45 * (float) Math.PI / 180));
        return mesh;
    }

    /**
     * Crown: the head box of a helmet (64x32 armour texture) whose crown band (the top six texture rows of the sides)
     * sits on top of the head: lifted by three pixels and not stretched in height, a little wider than a helmet so it
     * shows over one.
     */
    /**
     * S5 vampire fangs (owner decision 2026-12-09, our own model in the Artifacts style): a row of teeth in front of
     * the mouth with two longer fangs at its ends.
     */
    static MeshDefinition vampireFangs() {
        CubeListBuilder head = CubeListBuilder.create();
        head.texOffs(0, 0);
        head.addBox(-2, -2, -4.75F, 4, 1, 1);
        head.texOffs(0, 4);
        head.addBox(-2, -1, -4.75F, 1, 1, 1);
        head.texOffs(4, 4);
        head.addBox(1, -1, -4.75F, 1, 1, 1);
        return emptyHat(head);
    }

    static MeshDefinition crown() {
        CubeListBuilder head = CubeListBuilder.create();
        head.texOffs(0, 0);
        head.addBox(-4, -11, -4, 8, 8, 8, new CubeDeformation(1.1F, 0, 1.1F));
        return emptyHat(head);
    }

    // ---- body (Artifacts BodyMeshDefinitions) ----

    private static MeshDefinition centeredNecklace(CubeListBuilder body) {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        mesh.getRoot().addOrReplaceChild("body",
                body.texOffs(0, 0).addBox(-(2 * 8 + 1) / 2F, -1 / 2F, -(2 * 4 + 1) / 2F, 2 * 8 + 1, 2 * 12 + 1, 2 * 4 + 1),
                PartPose.ZERO.withScale(0.51F));
        mesh.getRoot().retainExactParts(Set.of("body"));
        return mesh;
    }

    private static MeshDefinition necklace(CubeListBuilder body) {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        mesh.getRoot().addOrReplaceChild("body",
                body.texOffs(0, 0).addBox(-(2 * 8) / 2F, -1 / 2F, -(2 * 4 + 1) / 2F, 2 * 8, 2 * 12 + 1, 2 * 4 + 1),
                PartPose.ZERO.withScale(0.51F));
        mesh.getRoot().retainExactParts(Set.of("body"));
        return mesh;
    }

    static MeshDefinition pendant() {
        CubeListBuilder body = CubeListBuilder.create();
        body.texOffs(50, 0);
        body.addBox(-1, 4.5F, -5, 2, 2, 1);
        return necklace(body);
    }

    static MeshDefinition charmOfSinking() {
        CubeListBuilder body = CubeListBuilder.create();
        body.texOffs(50, 0);
        body.addBox(-1, 3.5F, -5, 2, 4, 1);
        return necklace(body);
    }

    // ---- belt charms (Artifacts BeltMeshDefinitions): a belt with one charm, posed by WornBeltModel ----

    private static MeshDefinition belt(CubeListBuilder charm) {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        mesh.getRoot().addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4, 0, -2, 8, 12, 4, new CubeDeformation(0.5F)), PartPose.ZERO);
        mesh.getRoot().getChild("body").addOrReplaceChild("charm", charm, PartPose.ZERO);
        mesh.getRoot().retainPartsAndChildren(Set.of("body"));
        return mesh;
    }

    static MeshDefinition obsidianSkull() {
        CubeListBuilder charm = CubeListBuilder.create();
        charm.texOffs(0, 16);
        charm.addBox(-2.5F, 0, 0, 5, 3, 4);         // cranium
        charm.texOffs(18, 16);
        charm.addBox(-1.5F, 3, 0, 1, 1, 2);         // teeth
        charm.texOffs(18, 19);
        charm.addBox(0.5F, 3, 0, 1, 1, 2);
        return belt(charm);
    }

    static MeshDefinition antidoteVessel() {
        CubeListBuilder charm = CubeListBuilder.create();
        charm.texOffs(0, 16);
        charm.addBox(-2, 0, -2, 4, 6, 4);           // jar
        charm.texOffs(0, 26);
        charm.addBox(-1, -1, -1, 2, 1, 2);          // lid
        return belt(charm);
    }

    static MeshDefinition universalAttractor() {
        CubeListBuilder charm = CubeListBuilder.create();
        charm.texOffs(0, 16);
        charm.addBox(-2.5F, 0, 0, 5, 2, 1);
        charm.texOffs(0, 19);
        charm.addBox(-2.5F, 2, 0, 2, 4, 1);
        charm.texOffs(6, 19);
        charm.addBox(0.5F, 2, 0, 2, 4, 1);
        return belt(charm);
    }

    static MeshDefinition heartNecklace() {
        CubeListBuilder body = CubeListBuilder.create();
        body.texOffs(52, 0);
        body.addBox(-2.5F, 5.5F, -5, 2, 2, 1);
        body.texOffs(58, 0);
        body.addBox(0.5F, 5.5F, -5, 2, 2, 1);
        body.texOffs(52, 3);
        body.addBox(-1.5F, 6.5F, -5, 3, 2, 1);
        body.texOffs(60, 4);
        body.addBox(-0.5F, 8.5F, -5, 1, 1, 1);
        return centeredNecklace(body);
    }

    /** S5 lucky charm (owner decision 2026-12-09, our own model): a four-leaf clover on the heart necklace chain. */
    static MeshDefinition luckyCharm() {
        CubeListBuilder body = CubeListBuilder.create();
        body.texOffs(52, 0);
        body.addBox(-2.5F, 5.5F, -5, 5, 5, 1);
        return centeredNecklace(body);
    }

    static MeshDefinition charmOfShrinking() {
        CubeListBuilder body = CubeListBuilder.create();
        body.texOffs(52, 0);
        body.addBox(-3F / 2, 4.5F, -5, 3, 2, 1);
        body.texOffs(52, 3);
        body.addBox(-1F / 2, 6.5F, -5, 1, 1, 1);
        return centeredNecklace(body);
    }

    // ---- arms (Artifacts ArmsMeshDefinitions), both arms: a glove slot holds a pair ----

    private static MeshDefinition emptyArms(CubeListBuilder leftArm, CubeListBuilder rightArm, boolean slim) {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        mesh.getRoot().addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(5, 2, 0));
        mesh.getRoot().addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5, 2, 0));
        float armWidth = slim ? 3 : 4;
        mesh.getRoot().getChild("left_arm").addOrReplaceChild("artifact", leftArm, PartPose.offset(-1 + armWidth / 2, 10, 0));
        mesh.getRoot().getChild("right_arm").addOrReplaceChild("artifact", rightArm, PartPose.offset(1 - armWidth / 2, 10, 0));
        mesh.getRoot().retainPartsAndChildren(Set.of("left_arm", "right_arm"));
        return mesh;
    }

    static MeshDefinition glove(boolean slim) {
        return sleevedArms(CubeListBuilder.create(), CubeListBuilder.create(), slim);
    }

    /** Arms with sleeve and glove boxes around the given extra parts (Artifacts createSleevedArms). */
    private static MeshDefinition sleevedArms(CubeListBuilder leftArm, CubeListBuilder rightArm, boolean slim) {
        float armWidth = slim ? 3 : 4;
        leftArm.texOffs(0, 16);
        leftArm.addBox(-armWidth / 2, -12, -2, armWidth, 12, 4, new CubeDeformation(0.75F));
        rightArm.texOffs(16, 16);
        rightArm.addBox(-armWidth / 2, -12, -2, armWidth, 12, 4, new CubeDeformation(0.75F));
        leftArm.texOffs(0, 0);
        leftArm.addBox(-armWidth / 2, -12, -2, armWidth, 12, 4, new CubeDeformation(0.5F));
        rightArm.texOffs(16, 0);
        rightArm.addBox(-armWidth / 2, -12, -2, armWidth, 12, 4, new CubeDeformation(0.5F));
        return emptyArms(leftArm, rightArm, slim);
    }

    static MeshDefinition goldenHook(boolean slim) {
        CubeListBuilder leftArm = CubeListBuilder.create();
        CubeListBuilder rightArm = CubeListBuilder.create();
        leftArm.texOffs(32, 0);
        leftArm.addBox(-2.5F, 2, -0.5F, 5, 5, 1);    // hook
        rightArm.texOffs(48, 0);
        rightArm.addBox(-2.5F, 2, -0.5F, 5, 5, 1);
        leftArm.texOffs(32, 6);
        leftArm.addBox(-0.5F, 0, -0.5F, 1, 2, 1);    // hook base
        rightArm.texOffs(48, 6);
        rightArm.addBox(-0.5F, 0, -0.5F, 1, 2, 1);
        return sleevedArms(leftArm, rightArm, slim);
    }

    static MeshDefinition pickaxeHeater(boolean slim) {
        CubeListBuilder leftArm = CubeListBuilder.create();
        CubeListBuilder rightArm = CubeListBuilder.create();
        float armWidth = slim ? 3 : 4;
        float armDepth = 4;
        float deformationY = (12 + 0.5F * 2) / 12F;
        CubeDeformation deformation = new CubeDeformation(0, 2 * 0.5F / 12, 2 * 0.5F / 4);
        leftArm.texOffs(32, 0);
        leftArm.addBox(armWidth / 2 + 0.5F, 0.5F - 2 * deformationY - 1, -armDepth / 4, 1, 2, 2, deformation);
        rightArm.texOffs(48, 0);
        rightArm.addBox(-armWidth / 2 - 1.5F, 0.5F - 2 * deformationY - 1, -armDepth / 4, 1, 2, 2, deformation);
        return sleevedArms(leftArm, rightArm, slim);
    }

    /** Bracelet around the wrist (Artifacts createBracelet with size 3, height -5). */
    static MeshDefinition bracelet(boolean slim) {
        int size = 3;
        int h = -5;
        CubeListBuilder leftArm = CubeListBuilder.create();
        CubeListBuilder rightArm = CubeListBuilder.create();
        float armWidth = slim ? size - 1 : size;
        leftArm.texOffs(0, 0);
        leftArm.addBox(-1 - armWidth / 2, h, -1 - size / 2F, armWidth + 2, 2, 1);
        rightArm.texOffs(16, 0);
        rightArm.addBox(-1 - armWidth / 2, h, -1 - size / 2F, armWidth + 2, 2, 1);
        leftArm.texOffs(0, 3);
        leftArm.addBox(-1 - armWidth / 2, h, size / 2F, armWidth + 2, 2, 1);
        rightArm.texOffs(16, 3);
        rightArm.addBox(-1 - armWidth / 2, h, size / 2F, armWidth + 2, 2, 1);
        leftArm.texOffs(0, 6);
        leftArm.addBox(armWidth / 2, h, -size / 2F, 1, 2, size);
        rightArm.texOffs(16, 6);
        rightArm.addBox(armWidth / 2, h, -size / 2F, 1, 2, size);
        leftArm.texOffs(0, 12);
        leftArm.addBox(-1 - armWidth / 2, h, -size / 2F, 1, 2, size);
        rightArm.texOffs(16, 12);
        rightArm.addBox(-1 - armWidth / 2, h, -size / 2F, 1, 2, size);
        return emptyArms(leftArm, rightArm, slim);
    }

    static MeshDefinition claws(boolean slim) {
        CubeListBuilder leftArm = CubeListBuilder.create();
        CubeListBuilder rightArm = CubeListBuilder.create();
        leftArm.texOffs(0, 0);
        leftArm.addBox(slim ? -2 : -1.5F, 0, -1.5F, 3, 5, 1);
        rightArm.texOffs(8, 0);
        rightArm.addBox(slim ? -1 : -1.5F, 0, -1.5F, 3, 5, 1);
        leftArm.texOffs(0, 6);
        leftArm.addBox(slim ? -2 : -1.5F, 0, 0.5F, 3, 5, 1);
        rightArm.texOffs(8, 6);
        rightArm.addBox(slim ? -1 : -1.5F, 0, 0.5F, 3, 5, 1);
        leftArm.texOffs(16, 0);
        leftArm.addBox(slim ? 1 : 1.5F, 0, -1.5F, 1, 4, 1);
        rightArm.texOffs(20, 0);
        rightArm.addBox(slim ? -2 : -2.5F, 0, -1.5F, 1, 4, 1);
        leftArm.texOffs(16, 6);
        leftArm.addBox(slim ? 1 : 1.5F, 0, 0.5F, 1, 4, 1);
        rightArm.texOffs(20, 6);
        rightArm.addBox(slim ? -2 : -2.5F, 0, 0.5F, 1, 4, 1);
        return emptyArms(leftArm, rightArm, slim);
    }

    // ---- legs (Artifacts LegsMeshDefinitions) ----

    private static MeshDefinition legs(float delta, CubeListBuilder leftLeg, CubeListBuilder rightLeg) {
        CubeDeformation deformation = new CubeDeformation(delta);
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        mesh.getRoot().addOrReplaceChild("left_leg",
                leftLeg.texOffs(0, 0).addBox(-2, 0, -2, 4, 12, 4, deformation), PartPose.offset(1.9F, 12, 0));
        mesh.getRoot().addOrReplaceChild("right_leg",
                rightLeg.texOffs(16, 0).addBox(-2, 0, -2, 4, 12, 4, deformation), PartPose.offset(-1.9F, 12, 0));
        mesh.getRoot().retainExactParts(Set.of("left_leg", "right_leg"));
        return mesh;
    }

    private static MeshDefinition sleevedLegs(float delta, CubeListBuilder leftLeg, CubeListBuilder rightLeg) {
        CubeDeformation deformation = new CubeDeformation(delta + 0.25F);
        leftLeg.texOffs(0, 16);
        leftLeg.addBox(-2, 0, -2, 4, 12, 4, deformation);
        rightLeg.texOffs(16, 16);
        rightLeg.addBox(-2, 0, -2, 4, 12, 4, deformation);
        return legs(delta, leftLeg, rightLeg);
    }

    static MeshDefinition boots(float delta) {
        CubeListBuilder leftLeg = CubeListBuilder.create();
        CubeListBuilder rightLeg = CubeListBuilder.create();
        CubeDeformation deformation = new CubeDeformation(delta, delta / 4, delta / 4);
        leftLeg.texOffs(0, 16);
        leftLeg.addBox(-2, 12 - 3 + delta * 3 / 4, -3F - delta * 5 / 4, 4, 3, 1, deformation);
        rightLeg.texOffs(16, 16);
        rightLeg.addBox(-2, 12 - 3 + delta * 3 / 4, -3F - delta * 5 / 4, 4, 3, 1, deformation);
        return legs(delta, leftLeg, rightLeg);
    }

    static MeshDefinition bunnyHoppers() {
        CubeListBuilder leftLeg = CubeListBuilder.create();
        CubeListBuilder rightLeg = CubeListBuilder.create();
        leftLeg.texOffs(32, 9);
        leftLeg.addBox(-0.5F, 10, -7.5F, 1, 1, 1);
        rightLeg.texOffs(32, 25);
        rightLeg.addBox(-0.5F, 10, -7.5F, 1, 1, 1);
        leftLeg.texOffs(52, 6);
        leftLeg.addBox(-1, 9, 2, 2, 2, 2);
        rightLeg.texOffs(52, 22);
        rightLeg.addBox(-1, 9, 2, 2, 2, 2);
        leftLeg.texOffs(32, 0);
        leftLeg.addBox(-2.5F, 8.51F, -7.01F, 5, 4, 5);
        rightLeg.texOffs(32, 16);
        rightLeg.addBox(-2.5F, 8.51F, -7, 5, 4, 5);
        MeshDefinition mesh = sleevedLegs(0.51F, leftLeg, rightLeg);
        mesh.getRoot().getChild("left_leg").addOrReplaceChild("left_ear",
                CubeListBuilder.create().texOffs(52, 0).addBox(-3.15F, 3.51F, -3.01F, 2, 5, 1),
                PartPose.rotation(0, -0.2617994F, 0));
        mesh.getRoot().getChild("right_leg").addOrReplaceChild("left_ear",
                CubeListBuilder.create().texOffs(52, 16).addBox(-3.15F, 3.51F, -3, 2, 5, 1),
                PartPose.rotation(0, -0.2617994F, 0));
        mesh.getRoot().getChild("left_leg").addOrReplaceChild("right_ear",
                CubeListBuilder.create().texOffs(58, 0).addBox(1.15F, 3.51F, -3.01F, 2, 5, 1),
                PartPose.rotation(0, 0.2617994F, 0));
        mesh.getRoot().getChild("right_leg").addOrReplaceChild("right_ear",
                CubeListBuilder.create().texOffs(58, 16).addBox(1.15F, 3.51F, -3, 2, 5, 1),
                PartPose.rotation(0, 0.2617994F, 0));
        return mesh;
    }

    static MeshDefinition kittySlippers() {
        CubeListBuilder leftLeg = CubeListBuilder.create();
        CubeListBuilder rightLeg = CubeListBuilder.create();
        leftLeg.texOffs(32, 9);
        leftLeg.addBox(-2, 7.51F, -4, 1, 1, 2);      // ears
        rightLeg.texOffs(32, 25);
        rightLeg.addBox(-2, 7.51F, -4, 1, 1, 2);
        leftLeg.texOffs(38, 9);
        leftLeg.addBox(1, 7.51F, -4, 1, 1, 2);
        rightLeg.texOffs(38, 25);
        rightLeg.addBox(1, 7.51F, -4, 1, 1, 2);
        leftLeg.texOffs(44, 9);
        leftLeg.addBox(-1.5F, 10.51F, -8, 3, 2, 1);  // noses
        rightLeg.texOffs(44, 25);
        rightLeg.addBox(-1.5F, 10.51F, -8, 3, 2, 1);
        leftLeg.texOffs(32, 0);
        leftLeg.addBox(-2.5F, 8.51F, -7.01F, 5, 4, 5);  // slippers
        rightLeg.texOffs(32, 16);
        rightLeg.addBox(-2.5F, 8.51F, -7, 5, 4, 5);
        return sleevedLegs(0.51F, leftLeg, rightLeg);
    }

    static MeshDefinition flippers() {
        CubeListBuilder leftLeg = CubeListBuilder.create();
        CubeListBuilder rightLeg = CubeListBuilder.create();
        leftLeg.texOffs(0, 16);
        leftLeg.addBox(-2, 11.5F, -16, 9, 0, 20);
        rightLeg.texOffs(0, 36);
        rightLeg.addBox(-7, 11.5F, -16, 9, 0, 20);
        return legs(0.5F, leftLeg, rightLeg);
    }

    /** Artifacts LegsMeshDefinitions.createSnowshoes (S5). */
    static MeshDefinition snowshoes() {
        CubeListBuilder leftLeg = CubeListBuilder.create();
        CubeListBuilder rightLeg = CubeListBuilder.create();
        leftLeg.texOffs(0, 16);
        leftLeg.addBox(-2.5F, 11.5F, -10, 10, 0, 22);
        rightLeg.texOffs(0, 16 + 22);
        rightLeg.addBox(-10 + 2.5F, 11.5F, -10, 10, 0, 22);
        return legs(0.5F, leftLeg, rightLeg);
    }

    static MeshDefinition steadfastSpikes() {
        CubeListBuilder leftLeg = CubeListBuilder.create();
        CubeListBuilder rightLeg = CubeListBuilder.create();
        leftLeg.texOffs(32, 0);
        leftLeg.addBox(-1.5F, 9, -7, 1, 3, 5);
        rightLeg.texOffs(43, 0);
        rightLeg.addBox(-1.5F, 9, -7, 1, 3, 5);
        leftLeg.texOffs(32, 8);
        leftLeg.addBox(0.5F, 9, -7, 1, 3, 5);
        rightLeg.texOffs(43, 8);
        rightLeg.addBox(0.5F, 9, -7, 1, 3, 5);
        return sleevedLegs(0.5F, leftLeg, rightLeg);
    }
}
