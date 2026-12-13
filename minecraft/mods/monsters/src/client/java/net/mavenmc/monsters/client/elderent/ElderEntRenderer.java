package net.mavenmc.monsters.client.elderent;

import com.mojang.blaze3d.vertex.PoseStack;
import net.mavenmc.monsters.TrueMonsters;
import net.mavenmc.monsters.elderent.ElderEnt;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.LivingEntityEmissiveLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

/** Renders the Elder Ent twice the model's size, with glowing eyes; it blinks now and then. */
public class ElderEntRenderer extends MobRenderer<ElderEnt, ElderEntRenderState, ElderEntModel> {
    private static final Identifier TEXTURE = TrueMonsters.id("textures/entity/elder_ent/elder_ent.png");
    private static final Identifier GLOW = TrueMonsters.id("textures/entity/elder_ent/elder_ent_glow.png");
    public static final float SCALE = 2.0F;

    public ElderEntRenderer(EntityRendererProvider.Context context) {
        super(context, new ElderEntModel(context.bakeLayer(ElderEntModel.LAYER)), 3.0F);
        addLayer(new LivingEntityEmissiveLayer<>(this, state -> GLOW, (state, ageInTicks) -> state.blink ? 0.0F : 1.0F,
                new ElderEntModel(context.bakeLayer(ElderEntModel.LAYER)), RenderTypes::entityTranslucentEmissive,
                false));
    }

    @Override
    public ElderEntRenderState createRenderState() {
        return new ElderEntRenderState();
    }

    @Override
    public void extractRenderState(ElderEnt ent, ElderEntRenderState state, float partialTicks) {
        super.extractRenderState(ent, state, partialTicks);
        state.idleAnimationState.copyFrom(ent.idleAnimationState);
        state.roarAnimationState.copyFrom(ent.roarAnimationState);
        state.slamRoot = ent.slamRoot;
        state.slamTicks = ent.tickCount - ent.slamStart + partialTicks;
        state.blink = (ent.tickCount + ent.getId() * 37) % 100 < 4;      // a blink every 5 s
    }

    @Override
    protected void scale(ElderEntRenderState state, PoseStack poseStack) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }

    /** Roots and crown reach far beyond the trunk's hitbox. */
    @Override
    protected AABB getBoundingBoxForCulling(ElderEnt ent, float partialTicks) {
        return ent.getBoundingBox().inflate(3.5, 0.5, 3.5);
    }

    @Override
    public Identifier getTextureLocation(ElderEntRenderState state) {
        return TEXTURE;
    }
}
