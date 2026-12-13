package net.mavenmc.monsters.client.dryad;

import net.mavenmc.monsters.TrueMonsters;
import net.mavenmc.monsters.dryad.Dryad;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.LivingEntityEmissiveLayer;
import net.minecraft.client.renderer.entity.state.SkeletonRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Items;

/**
 * Renders the Dryad like a vanilla skeleton (bow drawn when it aims, arms raised when it attacks with the sword, the
 * held item in its hand), with the texture read from the owner's concept sheet and a glow layer for its two eyes.
 * Without an armour layer: it never wears armour.
 */
public class DryadRenderer extends HumanoidMobRenderer<Dryad, SkeletonRenderState, DryadModel> {
    private static final Identifier TEXTURE = TrueMonsters.id("textures/entity/dryad/dryad.png");
    private static final Identifier GLOW = TrueMonsters.id("textures/entity/dryad/dryad_glow.png");

    public DryadRenderer(EntityRendererProvider.Context context) {
        super(context, new DryadModel(context.bakeLayer(DryadModel.LAYER)), 0.5F);
        addLayer(new LivingEntityEmissiveLayer<>(this, state -> GLOW, (state, ageInTicks) -> 1.0F,
                new DryadModel(context.bakeLayer(DryadModel.LAYER)), RenderTypes::entityTranslucentEmissive, false));
    }

    @Override
    public SkeletonRenderState createRenderState() {
        return new SkeletonRenderState();
    }

    @Override
    public void extractRenderState(Dryad dryad, SkeletonRenderState state, float partialTicks) {
        super.extractRenderState(dryad, state, partialTicks);
        state.isAggressive = dryad.isAggressive();
        state.isShaking = false;
        state.isHoldingBow = dryad.isArcher();
    }

    /** The vanilla skeleton's bow pose: it draws the bow while it aims at its target. */
    @Override
    protected HumanoidModel.ArmPose getArmPose(Dryad dryad, HumanoidArm arm) {
        return dryad.getMainArm() == arm && dryad.isAggressive() && dryad.isArcher()
                ? HumanoidModel.ArmPose.BOW_AND_ARROW : super.getArmPose(dryad, arm);
    }

    @Override
    public Identifier getTextureLocation(SkeletonRenderState state) {
        return TEXTURE;
    }
}
