package net.mavenmc.accessories.client.mimic;

import net.mavenmc.accessories.TrueAccessories;
import net.mavenmc.accessories.mimic.Mimic;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** Ported from Artifacts (MIT, Copyright (c) 2019 Wouter Pauwels), S4 Mimic. */
public class MimicRenderer extends MobRenderer<Mimic, MimicRenderState, MimicModel> {

    private static final Identifier TEXTURE = TrueAccessories.id("textures/entity/mimic.png");

    private final MimicChestMaterials chestMaterials;

    public MimicRenderer(EntityRendererProvider.Context context) {
        super(context, new MimicModel(context.bakeLayer(MimicModel.LAYER_LOCATION)), 0.45F);
        this.chestMaterials = new MimicChestMaterials();
        addLayer(new MimicChestLayer(this, context.getModelSet(), context.getSprites()));
    }

    @Override
    public MimicRenderState createRenderState() {
        return new MimicRenderState();
    }

    @Override
    public void extractRenderState(Mimic mimic, MimicRenderState renderState, float partialTicks) {
        super.extractRenderState(mimic, renderState, partialTicks);
        renderState.ticksInAir = mimic.ticksInAir > 0 ? mimic.ticksInAir - 1 + partialTicks : 0;
        renderState.chestMaterial = chestMaterials.getChestSprite();
    }

    @Override
    public Identifier getTextureLocation(MimicRenderState entity) {
        return TEXTURE;
    }
}
