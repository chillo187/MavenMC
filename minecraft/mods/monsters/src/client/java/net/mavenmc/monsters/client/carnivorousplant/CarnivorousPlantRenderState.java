package net.mavenmc.monsters.client.carnivorousplant;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

/** Render state of the Carnivorous Plant: its animation states. */
public class CarnivorousPlantRenderState extends LivingEntityRenderState {
    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState snapAnimationState = new AnimationState();
}
