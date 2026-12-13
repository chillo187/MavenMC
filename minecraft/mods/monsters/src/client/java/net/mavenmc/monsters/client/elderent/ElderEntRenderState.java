package net.mavenmc.monsters.client.elderent;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

/** Render state of the Elder Ent: animation states, the striking root, blinking. */
public class ElderEntRenderState extends LivingEntityRenderState {
    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState roarAnimationState = new AnimationState();
    /** The root that strikes (-1: none) and how far the strike is, in ticks. */
    public int slamRoot = -1;
    public float slamTicks;
    public boolean blink;
}
