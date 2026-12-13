package net.mavenmc.monsters.client.ghoststump;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

/** Render state of the Ghost Stump: animation states, whether it is awake, how far it sits. */
public class GhostStumpRenderState extends LivingEntityRenderState {
    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState swingAnimationState = new AnimationState();
    public final AnimationState rootsAnimationState = new AnimationState();
    public boolean awake;
    /** 0 standing, 1 sitting (it sits down to rest while it is peaceful). */
    public float sit;
}
