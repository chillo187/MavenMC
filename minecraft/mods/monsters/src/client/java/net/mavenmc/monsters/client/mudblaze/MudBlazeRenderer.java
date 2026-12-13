package net.mavenmc.monsters.client.mudblaze;

import net.mavenmc.monsters.TrueMonsters;
import net.mavenmc.monsters.mudblaze.MudBlaze;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.blaze.BlazeModel;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;

/**
 * Renders the Mud Blaze with the original blaze model (vanilla BlazeModel and model layer) and its own texture, plus
 * its flower: the vanilla poppy or dandelion block on its head. Unlike the vanilla blaze it is lit by its surroundings (it does not burn).
 */
public class MudBlazeRenderer extends MobRenderer<MudBlaze, MudBlazeRenderState, BlazeModel> {
    private static final Identifier TEXTURE = TrueMonsters.id("textures/entity/mud_blaze/mud_blaze.png");
    private static final BlockDisplayContext BLOCK_DISPLAY_CONTEXT = BlockDisplayContext.create();
    private final BlockModelResolver blockModelResolver;

    public MudBlazeRenderer(EntityRendererProvider.Context context) {
        super(context, new BlazeModel(context.bakeLayer(ModelLayers.BLAZE)), 0.5F);
        this.blockModelResolver = context.getBlockModelResolver();
        addLayer(new MudBlazeFlowerLayer(this));
    }

    @Override
    public MudBlazeRenderState createRenderState() {
        return new MudBlazeRenderState();
    }

    @Override
    public void extractRenderState(MudBlaze blaze, MudBlazeRenderState state, float partialTicks) {
        super.extractRenderState(blaze, state, partialTicks);
        state.flower = blaze.getFlower();
        blockModelResolver.update(state.flowerBlock, state.flower == MudBlaze.Flower.DANDELION
                ? Blocks.DANDELION.defaultBlockState() : Blocks.POPPY.defaultBlockState(), BLOCK_DISPLAY_CONTEXT);
    }

    @Override
    public Identifier getTextureLocation(MudBlazeRenderState state) {
        return TEXTURE;
    }
}
