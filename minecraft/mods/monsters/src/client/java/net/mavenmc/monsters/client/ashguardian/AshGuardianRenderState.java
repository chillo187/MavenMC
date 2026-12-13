package net.mavenmc.monsters.client.ashguardian;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

/** Render state of the Ash Guardian: its animation states and whether a shockwave is running (brighter glow). */
public class AshGuardianRenderState extends LivingEntityRenderState {
    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState strikeAnimationState = new AnimationState();
    public final AnimationState shockwaveAnimationState = new AnimationState();
    public boolean shockwaving;
}
