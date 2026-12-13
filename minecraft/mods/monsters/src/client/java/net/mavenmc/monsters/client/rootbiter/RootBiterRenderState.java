package net.mavenmc.monsters.client.rootbiter;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

/** Render state of the Root Biter: its animation states and how deep it sits in the ground (0 up, 1 buried). */
public class RootBiterRenderState extends LivingEntityRenderState {
    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState biteAnimationState = new AnimationState();
    public final AnimationState hiddenAnimationState = new AnimationState();
    public float sink;
}
