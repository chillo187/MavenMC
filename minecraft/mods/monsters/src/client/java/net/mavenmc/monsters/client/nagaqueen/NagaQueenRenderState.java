package net.mavenmc.monsters.client.nagaqueen;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

/** Render state of the Naga Queen: animation states. */
public class NagaQueenRenderState extends LivingEntityRenderState {
    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState hissAnimationState = new AnimationState();
    public final AnimationState biteAnimationState = new AnimationState();
}
