package net.mavenmc.monsters.client.flameghost;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

/** Render state of the Flame Ghost: its animation states. */
public class FlameGhostRenderState extends LivingEntityRenderState {
    public final AnimationState hoverAnimationState = new AnimationState();
    public final AnimationState shootAnimationState = new AnimationState();
}
