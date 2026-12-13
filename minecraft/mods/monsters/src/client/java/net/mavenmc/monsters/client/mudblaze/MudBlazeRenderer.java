package net.mavenmc.monsters.client.mudblaze;

import net.mavenmc.monsters.TrueMonsters;
import net.mavenmc.monsters.mudblaze.MudBlaze;
import net.minecraft.client.model.monster.blaze.BlazeModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

/**
 * Renders the Mud Blaze with the original BlazeModel and its own texture. Unlike the vanilla blaze it is lit by its
 * surroundings (it does not burn).
 */
public class MudBlazeRenderer extends MobRenderer<MudBlaze, LivingEntityRenderState, BlazeModel> {
    private static final Identifier TEXTURE = TrueMonsters.id("textures/entity/mud_blaze/mud_blaze.png");

    public MudBlazeRenderer(EntityRendererProvider.Context context) {
        super(context, new BlazeModel(context.bakeLayer(MudBlazeLayer.LAYER)), 0.5F);
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return TEXTURE;
    }
}
