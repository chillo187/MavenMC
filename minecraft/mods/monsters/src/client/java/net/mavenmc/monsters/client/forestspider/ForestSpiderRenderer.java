package net.mavenmc.monsters.client.forestspider;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.mavenmc.monsters.TrueMonsters;
import net.mavenmc.monsters.forestspider.ForestSpider;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.LivingEntityEmissiveLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/**
 * Renders the Forest Spider: texture read from the owner's concept sheet, plus a glow layer for its yellow eyes
 * (vanilla emissive layer: they shine in the dark like the vanilla spider's red eyes). Dies on its back like the
 * vanilla spider. Climbing it is drawn upright against the wall, its legs walking; abseiling, its thread runs up from
 * its back to where it hangs from.
 */
public class ForestSpiderRenderer extends MobRenderer<ForestSpider, ForestSpiderRenderState, ForestSpiderModel> {
    /** Upright on a wall: turned round this height (blocks; model space points down) and moved this far to the wall. */
    private static final float CLIMB_PIVOT_Y = -0.45F;
    private static final float CLIMB_TO_WALL = -0.3F;
    private static final Identifier TEXTURE = TrueMonsters.id("textures/entity/forest_spider/forest_spider.png");
    private static final Identifier GLOW = TrueMonsters.id("textures/entity/forest_spider/forest_spider_glow.png");

    public ForestSpiderRenderer(EntityRendererProvider.Context context) {
        super(context, new ForestSpiderModel(context.bakeLayer(ForestSpiderModel.LAYER)), 0.9F);
        addLayer(new LivingEntityEmissiveLayer<>(this, state -> GLOW, (state, ageInTicks) -> 1.0F,
                new ForestSpiderModel(context.bakeLayer(ForestSpiderModel.LAYER)),
                RenderTypes::entityTranslucentEmissive, false));
    }

    @Override
    protected float getFlipDegrees() {
        return 180.0F;
    }

    @Override
    public ForestSpiderRenderState createRenderState() {
        return new ForestSpiderRenderState();
    }

    @Override
    public void extractRenderState(ForestSpider spider, ForestSpiderRenderState state, float partialTicks) {
        super.extractRenderState(spider, state, partialTicks);
        state.idleAnimationState.copyFrom(spider.idleAnimationState);
        state.biteAnimationState.copyFrom(spider.biteAnimationState);
        state.shootAnimationState.copyFrom(spider.shootAnimationState);
        state.climb = spider.climbAmount(partialTicks);
        state.climbMoving = spider.isClimbMoving();
        float anchor = spider.threadAnchor();
        double y = spider.yo + (spider.getY() - spider.yo) * partialTicks;
        state.thread = Float.isNaN(anchor) ? 0.0F
                : (float) Math.max(0.0, anchor - y - ForestSpider.SPINNERET_HEIGHT);
    }

    /**
     * Climbing: the spider turns upright against the wall in front of it, head up and legs on the wall (it faces the
     * wall while it climbs), turning round the middle of its hitbox and moving against the wall.
     */
    @Override
    protected void scale(ForestSpiderRenderState state, PoseStack poseStack) {
        if (state.climb > 0.0F) {
            poseStack.translate(0.0F, 0.0F, CLIMB_TO_WALL * state.climb);
            poseStack.rotateAround(Axis.XP.rotationDegrees(-90.0F * state.climb), 0.0F, CLIMB_PIVOT_Y, 0.0F);
        }
    }

    @Override
    public Identifier getTextureLocation(ForestSpiderRenderState state) {
        return TEXTURE;
    }
}
