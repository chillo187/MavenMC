package net.mavenmc.monsters.client.magmamonitor;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

/** Render state of the Magma Monitor: its animation states and whether it is breathing fire (brighter glow). */
public class MagmaMonitorRenderState extends LivingEntityRenderState {
    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState attackAnimationState = new AnimationState();
    public final AnimationState breathAnimationState = new AnimationState();
    public boolean breathingFire;
}
