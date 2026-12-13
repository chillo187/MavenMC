package net.mavenmc.monsters.client.blossommoth;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

/** Render state of the Blossom Moth: its animation states and whether it sits on a trunk or wall. */
public class BlossomMothRenderState extends LivingEntityRenderState {
    public final AnimationState flutterAnimationState = new AnimationState();
    public final AnimationState diveAnimationState = new AnimationState();
    public final AnimationState pollenAnimationState = new AnimationState();
    public final AnimationState restAnimationState = new AnimationState();
    public boolean clinging;
}
