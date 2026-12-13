package net.mavenmc.monsters.client.forestspider;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

/** Render state of the Forest Spider: its animation states. */
public class ForestSpiderRenderState extends LivingEntityRenderState {
    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState biteAnimationState = new AnimationState();
    public final AnimationState shootAnimationState = new AnimationState();
    /** 0 level, 1 upright against a wall it climbs. */
    public float climb;
}
