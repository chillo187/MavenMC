package net.mavenmc.monsters.client.forestspider;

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
 * vanilla spider.
 */
public class ForestSpiderRenderer extends MobRenderer<ForestSpider, ForestSpiderRenderState, ForestSpiderModel> {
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
    }

    @Override
    public Identifier getTextureLocation(ForestSpiderRenderState state) {
        return TEXTURE;
    }
}
