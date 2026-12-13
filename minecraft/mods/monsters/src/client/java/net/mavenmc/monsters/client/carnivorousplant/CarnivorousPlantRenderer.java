package net.mavenmc.monsters.client.carnivorousplant;

import net.mavenmc.monsters.TrueMonsters;
import net.mavenmc.monsters.carnivorousplant.CarnivorousPlant;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/** Renders the Carnivorous Plant with the texture read from the owner's concept sheet. */
public class CarnivorousPlantRenderer extends MobRenderer<CarnivorousPlant, CarnivorousPlantRenderState,
        CarnivorousPlantModel> {
    private static final Identifier TEXTURE = TrueMonsters.id("textures/entity/carnivorous_plant/carnivorous_plant.png");

    public CarnivorousPlantRenderer(EntityRendererProvider.Context context) {
        super(context, new CarnivorousPlantModel(context.bakeLayer(CarnivorousPlantModel.LAYER)), 0.6F);
    }

    @Override
    public CarnivorousPlantRenderState createRenderState() {
        return new CarnivorousPlantRenderState();
    }

    @Override
    public void extractRenderState(CarnivorousPlant plant, CarnivorousPlantRenderState state, float partialTicks) {
        super.extractRenderState(plant, state, partialTicks);
        state.idleAnimationState.copyFrom(plant.idleAnimationState);
        state.snapAnimationState.copyFrom(plant.snapAnimationState);
    }

    @Override
    public Identifier getTextureLocation(CarnivorousPlantRenderState state) {
        return TEXTURE;
    }
}
