package net.mavenmc.monsters.client.ghoststump;

import net.mavenmc.monsters.TrueMonsters;
import net.mavenmc.monsters.ghoststump.GhostStump;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.LivingEntityEmissiveLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;

/**
 * Renders the Ghost Stump: texture read from the owner's concept sheet, a glow layer for its eyes (bright while it is
 * awake, a faint glimmer while it sleeps by day) and the daisy on its head.
 */
public class GhostStumpRenderer extends MobRenderer<GhostStump, GhostStumpRenderState, GhostStumpModel> {
    private static final Identifier TEXTURE = TrueMonsters.id("textures/entity/ghost_stump/ghost_stump.png");
    private static final Identifier GLOW = TrueMonsters.id("textures/entity/ghost_stump/ghost_stump_glow.png");
    private static final BlockDisplayContext BLOCK_DISPLAY_CONTEXT = BlockDisplayContext.create();
    private final BlockModelResolver blockModelResolver;

    public GhostStumpRenderer(EntityRendererProvider.Context context) {
        super(context, new GhostStumpModel(context.bakeLayer(GhostStumpModel.LAYER)), 0.6F);
        this.blockModelResolver = context.getBlockModelResolver();
        addLayer(new LivingEntityEmissiveLayer<>(this, state -> GLOW, (state, ageInTicks) -> state.awake ? 1.0F : 0.25F,
                new GhostStumpModel(context.bakeLayer(GhostStumpModel.LAYER)), RenderTypes::entityTranslucentEmissive,
                false));
        addLayer(new GhostStumpFlowerLayer(this));
    }

    @Override
    public GhostStumpRenderState createRenderState() {
        return new GhostStumpRenderState();
    }

    @Override
    public void extractRenderState(GhostStump stump, GhostStumpRenderState state, float partialTicks) {
        super.extractRenderState(stump, state, partialTicks);
        state.idleAnimationState.copyFrom(stump.idleAnimationState);
        state.swingAnimationState.copyFrom(stump.swingAnimationState);
        state.rootsAnimationState.copyFrom(stump.rootsAnimationState);
        state.awake = stump.isAwake();
        blockModelResolver.update(state.flowerBlock, Blocks.OXEYE_DAISY.defaultBlockState(), BLOCK_DISPLAY_CONTEXT);
    }

    @Override
    public Identifier getTextureLocation(GhostStumpRenderState state) {
        return TEXTURE;
    }
}
